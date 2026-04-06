# Lemmatizer Service

Small Python service used by the backend `lemmatizer` module.

## Requirements

- Python 3.13

## Install

```bash
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
copy .env.example .env
python -m spacy download da_core_news_sm
python -m spacy download de_core_news_sm
python -m spacy download en_core_web_sm
python -m spacy download es_core_news_sm
python -m spacy download fr_core_news_sm
python -m spacy download it_core_news_sm
python -m spacy download pt_core_news_sm
python -m spacy download sv_core_news_sm
```

## Run locally

```bash
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

The backend dev config expects the service at `http://localhost:8000`.

Currently loaded spaCy models:

- `da`
- `de`
- `en`
- `es`
- `fr`
- `it`
- `pt`
- `sv`

Other app languages currently fall back to the input text unchanged.

## Security

The lemmatization endpoint requires a bearer token issued by Keycloak.

Local config is loaded from `.env`.

Variables:

- `KEYCLOAK_ISSUER`
- `KEYCLOAK_JWKS_URL`
- `KEYCLOAK_REQUIRED_SCOPE`
- `KEYCLOAK_REQUIRED_AZP`

All variables are required and the service fails fast if they are missing.

## Health endpoints

- `GET /health/live`
- `GET /health/ready`

## Lemmatize text

Request:

```json
{
  "language": "de",
  "text": "Haeuser"
}
```

Response:

```json
{
  "result": "Haus"
}
```

Example:

```bash
curl -X POST http://localhost:8000/api/v1/lemmatizations \
  -H "Content-Type: application/json" \
  -d '{"language":"de","text":"Haeuser"}'
```
