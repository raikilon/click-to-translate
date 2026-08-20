# Application delivery

## Repository boundary

This repository owns application source, Dockerfiles, verification, immutable GHCR images, extension packages, and values coupled to application behavior.

The private GitOps deployment repository owns the versioned shared Helm chart, component deployment configuration, environment overlays, desired state, preview lifecycle, and production promotions. Argo CD reads that repository and applies its desired state.

The private infrastructure repository owns OpenTofu, the Infomaniak cluster, DNS, storage, cluster-wide controllers, External Secrets, and the Argo CD bootstrap. It does not change when an application version is published.

Runtime credentials remain in Infomaniak Barbican and generated Kubernetes Secrets. Secret values are not committed to any repository.

## Source-owned values

Each deployable component keeps one application contract beside its source:

- `backend/helm/values.yaml`
- `gateway/helm/values.yaml`
- `lemmatizer-service/helm/values.yaml`
- `web-app/helm/values.yaml`

These files contain ports, health endpoints, filesystem mounts, and other behavior coupled to the application artifact. Environment variables, Secret references, internal service addresses, release names, replicas, scaling, public hosts, and environment resources remain private deployment configuration.

Argo CD renders each component in this order:

1. Chart defaults from an exact `microservice-chart-vX.Y.Z` Git tag.
2. Component values from the exact application commit.
3. Stable component deployment values.
4. Preview, integration, or production values.
5. Generated release values and the immutable image digest.

## Pull requests

`push_to_pr` verifies changed components. `preview_artifacts` publishes changed images and creates an immutable request artifact. The trusted `request_preview_deployment` workflow validates that artifact and starts only `update-preview-state.yml` in the private deployment repository.

The private workflow writes Git desired state and has no Kubernetes credentials. Argo CD creates a commit-specific preview namespace and reconciles it. Pull-request E2E tests use the commit-specific preview URL. Closing the pull request removes its desired-state directory and Argo prunes the preview.

Each preview has a disposable PostgreSQL pod and a fresh realm on the dedicated shared preview Keycloak. Realm users, sessions, clients, roles, and claims are isolated by pull request. The single-replica preview gateway uses in-memory HTTP sessions and does not require Redis. Integration and production keep Redis-backed shared sessions.

Pull-request code never receives the deployment GitHub App key, its short-lived token, cluster credentials, Barbican credentials, or runtime secrets. Forked pull requests cannot request previews.

## Main publication

`push_to_main` builds only changed images, resolves the complete immutable digest manifest, publishes the application release, and starts `update-integration-state.yml`. The deployment workflow updates Git state; Argo CD deploys integration.

Run `push_to_main` once with `build_all=true` before the first deployment so all four official images exist.

## GitHub configuration

Install the deployment GitHub App only on the private deployment repository with `Actions: write`. The `deployment-dispatch` environment in this repository contains:

- `DEPLOYMENT_APP_CLIENT_ID`
- `DEPLOYMENT_APP_PRIVATE_KEY`
- `DEPLOYMENT_REPOSITORY_OWNER`
- `DEPLOYMENT_REPOSITORY_NAME`

The repository name secret must identify the private GitOps deployment repository, not the infrastructure repository. The app workflow receives a short-lived token restricted to that one repository and revokes it after dispatch.

Keep `EXTENSION_API_BASE_URL` and `INTEGRATION_HOST` as application repository variables. GHCR stores container images; workflow artifacts store reports and temporary metadata.

Set `PREVIEW_DOMAIN` as an application repository variable so the unprivileged PR workflow can calculate its commit-specific E2E URL.

## Promotion and rollback

Integration deploys automatically from immutable `main` artifacts. A manual promotion workflow in the deployment repository creates a production desired-state pull request from an integration-verified release. Merging that reviewed pull request is production approval.

A rollback reverts the desired-state commit or promotes an earlier verified state. It does not rebuild images or charts. Database migrations must remain backward compatible or use a separately reviewed restore or forward-fix procedure.
