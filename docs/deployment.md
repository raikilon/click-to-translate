# Application delivery

## Repository boundary

This repository owns application source code, Dockerfiles, component Helm charts, verification, and immutable artifact publication. It does not own Kubernetes credentials, environment hostnames, runtime values, preview dependencies, integration deployment, or production promotion.

The private `click-to-translate-infrastructure` repository owns OpenTofu, environment-specific Helm values, preview lifecycle, integration delivery, production approval, and cluster access. Application workflows communicate with it through authenticated repository dispatch events.

Runtime credentials remain in Infomaniak Barbican and Kubernetes Secrets. The private repository contains secret references and operational configuration, not secret values.

## Component charts

Every deployable component owns its chart beside its source:

- `backend/helm`
- `gateway/helm`
- `lemmatizer-service/helm`
- `web-app/helm`

The charts contain reusable manifests and safe example defaults. They intentionally contain no environment-specific values. Each component is installed as its own Helm release, allowing the private deployment workflows to upgrade only the components listed in a release manifest.

The gateway chart owns API ingress paths. The web chart owns the root ingress path. Stable service names let the independently managed releases communicate inside one namespace.

## Pull requests

`push_to_pr` selectively verifies changed components and lints the corresponding chart. `preview_artifacts` builds preview images only for changed components, resolves unchanged components to the immutable digest behind their official `main` image, and uploads a deployment-request artifact. The trusted `dispatch_preview` workflow runs from the default branch, validates the request against the triggering workflow, and dispatches it to the private repository.

Pull-request code never receives the private-repository dispatch token, kubeconfig, or runtime application secrets. Forked pull requests cannot request a preview deployment. Preview execution remains restricted to branches in this repository whose contributors are trusted to run code with the limited preview credentials.

Closing a pull request dispatches an exact cleanup request for its pull-request number.

## Main publication

`push_to_main` builds only changed component images. It packages the matching component charts as OCI artifacts in GHCR and creates a GitHub Release containing:

- The complete four-image digest manifest
- The charts for changed components
- Browser extension packages when the web component changed

The release manifest records the changed component list. The private repository uses that list to upgrade only those integration releases. Unchanged releases keep their current chart and image digest.

Run the workflow once with `build_all=true` before the first deployment so all four official images and charts exist.

## GitHub configuration

Configure these application repository values:

- Repository variable `DEPLOYMENT_REPOSITORY` with `raikilon/click-to-translate-infrastructure`
- Repository variable `EXTENSION_API_BASE_URL` with the official extension API origin
- Repository secret `DEPLOYMENT_REPOSITORY_TOKEN`

`DEPLOYMENT_REPOSITORY_TOKEN` should be a short-lived GitHub App token when available. A fine-grained token restricted to the private infrastructure repository and permission to create repository dispatch events is acceptable for the initial setup. It must not grant cluster, package-publish, or organization-administration access.

GHCR stores container images and OCI Helm charts. Workflow artifacts store reports and temporary metadata. Container images are never copied into workflow artifacts.

## Promotion and rollback

Production promotion no longer runs from this repository. The private repository records integration-verified manifests and exposes the manual production workflow.

Production consumes the exact OCI chart version and image digest verified in integration. A rollback selects an earlier integration-verified version in the private repository; it does not rebuild application artifacts. Database migrations must remain backward compatible or use a separately reviewed restore or forward-fix procedure.
