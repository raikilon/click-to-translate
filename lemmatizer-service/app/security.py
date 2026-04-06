import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from app.settings import settings


bearer_scheme = HTTPBearer(auto_error=False)
jwks_client: jwt.PyJWKClient | None = None


def initialize_security() -> None:
    global jwks_client
    jwks_client = jwt.PyJWKClient(settings.keycloak_jwks_url)


def clear_security() -> None:
    global jwks_client
    jwks_client = None


def validate_access_token(credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme)) -> dict:
    if credentials is None:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Missing bearer token")

    if credentials.scheme.lower() != "bearer":
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid authentication scheme")

    if jwks_client is None:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail="JWKS client not initialized")

    try:
        signing_key = jwks_client.get_signing_key_from_jwt(credentials.credentials)
        payload = jwt.decode(
            credentials.credentials,
            signing_key.key,
            algorithms=["RS256"],
            issuer=settings.keycloak_issuer,
            options={"require": ["exp", "iat", "iss"]},
        )
    except jwt.PyJWTError as exception:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid bearer token") from exception

    token_scope = payload.get("scope", "")
    scopes = set(token_scope.split()) if isinstance(token_scope, str) else set()
    if settings.keycloak_required_scope not in scopes:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Insufficient scope")

    if payload.get("azp") != settings.keycloak_required_azp:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Invalid authorized party")

    return payload
