# Application delivery

## Repository boundary

This repository owns application source code, Dockerfiles, component verification, immutable container images, extension packages, and the source-owned deployment values for each component. It does not own the shared Kubernetes templates, cluster credentials, environment hostnames, private environment overlays, preview dependencies, integration deployment, or production promotion.

The private `click-to-translate-infrastructure` repository owns OpenTofu, the reusable microservice chart, common component deployment values, environment overlays, preview lifecycle, integration delivery, production approval, and cluster access. Application workflows communicate with it through authenticated repository dispatch events.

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

The request records the pull-request commit and SHA-256 hash of every component values file. The trusted `dispatch_preview` workflow runs from the default branch, validates the request against the triggering workflow, and dispatches it to the private repository. The deployment workflow checks out that exact commit and rejects a values file whose hash differs.

Pull-request code never receives the private-repository dispatch token, kubeconfig, or runtime application secrets. Forked pull requests cannot request a preview deployment. Closing a pull request dispatches an exact cleanup request for its pull-request number.

## Main publication

`push_to_main` builds only changed component images and creates a GitHub Release containing:

- The complete four-image digest manifest.
- The exact application commit and SHA-256 hashes of all source-owned values files.
- Browser extension packages when the web component changed.

The private repository uses the changed-component list to upgrade only those integration releases. Unchanged releases keep their current image digest and running configuration.

Run the workflow once with `build_all=true` before the first deployment so all four official images exist.

## GitHub configuration

Configure these application repository values:

- Repository variable `DEPLOYMENT_REPOSITORY` with `raikilon/click-to-translate-infrastructure`.
- Repository variable `EXTENSION_API_BASE_URL` with the official extension API origin.
- Repository secret `DEPLOYMENT_REPOSITORY_TOKEN`.

`DEPLOYMENT_REPOSITORY_TOKEN` should be a short-lived GitHub App token when available. A fine-grained token restricted to the private infrastructure repository and permission to create repository dispatch events is acceptable initially. It must not grant cluster, package-publish, or organization-administration access.

GHCR stores container images. Workflow artifacts store reports and temporary metadata. Container images are never copied into workflow artifacts.

## Promotion and rollback

Production promotion runs only in the private repository. After integration tests pass, the private workflow records the exact application commit, values hashes, image digests, infrastructure commit, shared-chart tree, common-component-values tree, and environment-overlay trees.

Manual production promotion checks out those recorded application and infrastructure revisions. A rollback selects an earlier integration-verified version and does not rebuild artifacts. Database migrations must remain backward compatible or use a separately reviewed restore or forward-fix procedure.
