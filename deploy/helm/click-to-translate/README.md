# Click to Translate Helm chart

This chart deploys the backend, gateway, lemmatizer, and vocabulary web application. It expects PostgreSQL, Keycloak, Redis, an ingress controller, and certificate management to be provided by the platform.

## Secret contract

The chart never creates or stores secret values. Before installation, create the Secret named by `secrets.existingSecret` with these keys:

- `database-password`
- `gateway-oauth-client-secret`
- `backend-lemmatizer-client-secret`
- `deepl-auth-key`
- `redis-password`

Managed environments may additionally set `secrets.keys.databaseUrl` and `secrets.keys.databaseUsername`. When configured, the backend reads those values from the existing Secret instead of Helm values.

The preferred production flow is an external secret operator backed by a dedicated secret manager. GitHub Environment secrets can be used by a deployment workflow to create the Kubernetes Secret, but they must never be written to Helm values, workflow output, Terraform or OpenTofu state, or repository files.

## Immutable deployment

Set every `images.<component>.digest` value to a published `sha256` digest. When a digest is present, the chart ignores that image's tag. This lets integration, previews, and production promote the exact same image bytes.

## Validation

```shell
helm lint deploy/helm/click-to-translate --strict
helm template click-to-translate deploy/helm/click-to-translate
```

## Installation

```shell
helm upgrade --install click-to-translate deploy/helm/click-to-translate \
  --namespace click-to-translate \
  --create-namespace \
  --values values.integration.yaml \
  --atomic \
  --wait
```

Environment-specific values should live in the infrastructure repository. Keep only non-sensitive settings and Secret references in those files.

## Pull request previews

`previewDependencies.enabled` adds disposable PostgreSQL and Redis Deployments backed by `emptyDir`. Use it only in isolated pull request namespaces. Integration and production must keep it disabled and use managed services. A preview reuses the most recent `main` digest for unchanged application components and replaces only the digests built by that pull request.

The preview workflow registers an exact Keycloak redirect URI in a dedicated client for each PR and deletes that client when the PR closes. The preview GitHub Environment uses a service account restricted to client management; a wildcard hostname redirect and the bootstrap administrator are intentionally not used.

The official publish workflow updates a moving `main` tag only as a lookup index. Integration and production deployments resolve that tag to a digest before installing the chart. Immutable version and commit tags remain the release records, and Kubernetes always receives digest references.
