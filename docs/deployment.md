# Application delivery

## Repository boundary

This repository owns application source code, Dockerfiles, component verification, immutable container images, extension packages, and the source-owned deployment values for each component. It does not own the shared Kubernetes templates, cluster credentials, environment hostnames, private environment overlays, preview dependencies, integration deployment, or production promotion.

The private infrastructure repository owns OpenTofu, the reusable microservice chart, common component deployment values, environment overlays, preview lifecycle, integration delivery, production approval, and cluster access. Application workflows can only start two fixed deployment workflows through short-lived, repository-scoped GitHub App tokens.

Runtime credentials remain in Infomaniak Barbican and Kubernetes Secrets. Neither repository stores secret values in Helm values.

## Source-owned deployment values

Each deployable component owns one values contract beside its source:

- `backend/helm/values.yaml`
- `gateway/helm/values.yaml`
- `lemmatizer-service/helm/values.yaml`
- `web-app/helm/values.yaml`

These files contain only behavior coupled to the application artifact: ports, health probes, baseline resources, required filesystem mounts, and ingress paths. Environment variables, Kubernetes Secret bindings, internal service addresses, component release names, image-pull settings, replicas, scaling policy, and public hosts remain in the private repository.

The private repository merges the values in this order:

1. Shared microservice chart defaults.
2. The component values file from the exact application commit.
3. The private common deployment values for that component.
4. The private overlay for preview, integration, or production.
5. The immutable image digest and release-specific dynamic values.

Each component remains an independent Helm release. A normal release upgrades only the components listed in its release manifest, while a preview deploys all four components so unchanged services are available for end-to-end tests.

## Pull requests

`push_to_pr` selectively verifies changed components and validates each source-owned values contract. `preview_artifacts` builds preview images only for changed components, resolves unchanged components to the immutable digest behind their official `main` image, and uploads a deployment request artifact.

The request records the pull-request commit and SHA-256 hash of every component values file. When `preview_artifacts` completes, the trusted `request_preview_deployment` workflow definition from the default branch validates the request against that run and starts the fixed private preview workflow. The deployment workflow checks out that exact commit and rejects a values file whose hash differs.

Pull-request code never receives the deployment GitHub App private key, its short-lived token, kubeconfig, or runtime application secrets. Forked pull requests cannot request a preview deployment. Closing a pull request sends an exact cleanup request for its pull-request number.

## Main publication

`push_to_main` builds only changed component images and creates a GitHub Release containing:

- The complete four-image digest manifest.
- The exact application commit and SHA-256 hashes of all source-owned values files.
- Browser extension packages when the web component changed.

The private repository uses the changed-component list to upgrade only those integration releases. Unchanged releases keep their current image digest and running configuration.

Run the workflow once with `build_all=true` before the first deployment so all four official images exist.

## GitHub configuration

Create a GitHub App with only `Actions: write`, install it only on the private infrastructure repository, and create a `deployment-dispatch` environment in this repository. Restrict that environment to the protected `main` branch and configure these environment secrets:

- `DEPLOYMENT_APP_CLIENT_ID`.
- `DEPLOYMENT_APP_PRIVATE_KEY`.
- `DEPLOYMENT_REPOSITORY_OWNER`.
- `DEPLOYMENT_REPOSITORY_NAME`.

Keep `EXTENSION_API_BASE_URL` as a repository variable with the official extension API origin. The workflow requests a short-lived installation token restricted again to the one target repository and `Actions: write`, then revokes it at the end of the job. The public workflow and logs expose the secret names and fixed workflow filenames, but not the private repository identity, GitHub App key, token, private workflow logs, or deployment configuration.

GHCR stores container images. Workflow artifacts store reports and temporary metadata. Container images are never copied into workflow artifacts.

## Promotion and rollback

Production promotion runs only in the private repository. After integration tests pass, the private workflow records the exact application commit, values hashes, image digests, infrastructure commit, shared-chart tree, common-component-values tree, and environment-overlay trees.

Manual production promotion checks out those recorded application and infrastructure revisions. A rollback selects an earlier integration-verified version and does not rebuild artifacts. Database migrations must remain backward compatible or use a separately reviewed restore or forward-fix procedure.
