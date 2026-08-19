# Application delivery runbook

## Delivery model

The application repository owns source code, Dockerfiles, the application Helm chart, image publication, preview environments, integration deployment, and production promotion. The infrastructure repository owns the Infomaniak cluster, managed data services, platform controllers, Keycloak, and runtime secret delivery.

All Kubernetes deployments use immutable image digests. GHCR is the image registry; GitHub workflow artifacts and Releases carry test reports, browser-extension packages, Helm packages, and promotion manifests. Container images are not stored as workflow artifacts.

Protect `main` with required pull requests and the `push_to_pr / required` check. The `push_to_pr` workflow performs selective verification, while `preview` manages the secret-bearing ephemeral environment. The `push_to_main` workflow publishes official artifacts and deploys integration. These entry workflows delegate repeatable steps to repository-local composite actions under `.github/actions`, keeping triggers, permissions, environments, and job dependencies visible without duplicating implementation scripts. Protect the `integration` and `production` GitHub Environments with deployment history. Production must have required reviewers and must not allow administrators to bypass approval.

## Initial publication

Run the official publish workflow once with `build_all=true`. This creates the initial `main` lookup tag for every component. Later runs build only affected components and resolve unchanged components from those tags before recording their immutable digests.

Do not deploy a moving tag. The workflows resolve tags to digests before calling Helm.

## Repository configuration

Set the repository variable `EXTENSION_API_BASE_URL` to the public production API origin used by official extension packages.

Configure the `preview` GitHub Environment with:

- Variables: `PREVIEW_DOMAIN` and `PREVIEW_KEYCLOAK_ISSUER`.
- Secrets: `KUBECONFIG_BASE64`, `GHCR_PULL_USERNAME`, `GHCR_PULL_TOKEN`, `BACKEND_LEMMATIZER_CLIENT_SECRET`, `DEEPL_AUTH_KEY`, and `KEYCLOAK_PREVIEW_PROVISIONER_CLIENT_SECRET`.

The preview domain must have wildcard DNS and TLS for `*.PREVIEW_DOMAIN`. The Keycloak provisioner client is restricted to `view-clients` and `manage-clients`. Each pull request receives its own exact redirect URI and OAuth client; the close workflow deletes that client, Helm release, and namespace.

Configure the `integration` GitHub Environment with:

- Variables: `INTEGRATION_HOST`, `INTEGRATION_KEYCLOAK_ISSUER`, `INTEGRATION_REDIS_HOST`, `INTEGRATION_REDIS_PORT`, `INTEGRATION_REDIS_SSL`, `PREVIEW_ORIGIN`, `CHROME_EXTENSION_ORIGIN`, and `FIREFOX_EXTENSION_ORIGIN`.
- Secrets: `KUBECONFIG_BASE64`, `GHCR_PULL_USERNAME`, and `GHCR_PULL_TOKEN`.

For the initial self-hosted setup, use `click-to-translate-redis.click-to-translate-integration.svc.cluster.local` as `INTEGRATION_REDIS_HOST`, port `6379`, and SSL `false`.

Configure the `production` GitHub Environment with:

- Variables: `PRODUCTION_HOST`, `PRODUCTION_KEYCLOAK_ISSUER`, `PRODUCTION_REDIS_HOST`, `PRODUCTION_REDIS_PORT`, `PRODUCTION_REDIS_SSL`, `PREVIEW_ORIGIN`, `CHROME_EXTENSION_ORIGIN`, and `FIREFOX_EXTENSION_ORIGIN`.
- Secrets: `KUBECONFIG_BASE64`, `GHCR_PULL_USERNAME`, and `GHCR_PULL_TOKEN`.
- Required reviewers and disabled administrator bypass.

For the initial self-hosted setup, use `click-to-translate-redis.click-to-translate-production.svc.cluster.local` as `PRODUCTION_REDIS_HOST`, port `6379`, and SSL `false`.

Use a GitHub fine-grained token with package read access for cluster pulls. Prefer a dedicated machine account and rotate it without changing application manifests. Runtime database, OAuth, DeepL, Redis, and Keycloak credentials are delivered from Barbican by External Secrets and must not be duplicated in GitHub, Helm values, or workflow artifacts.

## Pull requests and previews

Pull-request CI detects affected components, runs their tests, and builds only the corresponding preview images. Unchanged components reuse the latest official `main` image by immutable digest. The preview deployment uses an isolated namespace, PostgreSQL, Redis, application release, and exact Keycloak client, then runs Playwright end-to-end tests.

Forked pull requests do not receive protected secrets and therefore cannot deploy previews. Review them with unprivileged CI only.

If automatic cleanup fails, delete the `pr-<number>` Helm release and namespace, then delete the matching `preview-pr-<number>` client in Keycloak. Check weekly for preview namespaces whose pull requests are no longer open.

## Integration and releases

A successful `main` publication deploys the complete digest set to integration and runs Playwright. Only after that gate passes does the workflow create a GitHub Release containing:

- A promotion manifest with the exact four image digests.
- The packaged Helm chart.
- Official browser-extension packages when the web component changed.

The release version and promotion manifest are the deployment bill of materials. Retain them even if moving GHCR tags are later updated.

## Production promotion and rollback

Start the production promotion workflow manually and enter the integration-tested release version. The inspection job displays the manifest before the production Environment approval is requested. Approval deploys the exact chart and image digests from that release; it does not rebuild anything.

Before approval, confirm database and Keycloak backups, current service health, pending migrations, change notes, and an on-call owner. After deployment, confirm rollout health and the production Playwright gate.

To roll back, rerun the production workflow with the previous successful release version. A database migration must be backward compatible with both application versions. If it is not, stop and execute the separately reviewed database restore or forward-fix procedure instead of rolling the application back blindly.

## Rotation and incident recovery

Rotate GHCR pull tokens by updating the Environment secret and restarting affected workloads. Rotate application runtime secrets in Barbican, wait for External Secrets to refresh the Kubernetes Secret, and restart only workloads that do not reload credentials dynamically. Rotate Keycloak client secrets in Keycloak and Barbican as one coordinated change.

For a failed deployment, preserve the workflow logs, promotion manifest, Helm history, pod events, and failing test trace before rollback. Never print secret values or decoded kubeconfigs into workflow logs.

## Production readiness gate

Before treating the initial single-replica data services as production, confirm all of these conditions:

- PostgreSQL dumps are stored outside the Kubernetes cluster and restore-tested for both application and Keycloak databases.
- Redis persistence and restart recovery are tested, and cache-loss behavior is understood.
- TLS, DNS, ingress, autoscaling, disruption budgets, and certificate renewal are verified.
- Database, application, Keycloak, cluster-capacity, and certificate-expiry alerts reach an on-call owner.
- The OpenTofu state encryption passphrase has an offline recovery copy.
- A database restore drill and an application rollback drill have completed successfully.

The initial PostgreSQL and Redis StatefulSets are persistent but not highly available. Accept the possible downtime explicitly, then move to replicated or managed services when the availability requirement grows.
