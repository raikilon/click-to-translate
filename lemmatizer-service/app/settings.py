from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):

    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    keycloak_issuer: str
    keycloak_jwks_url: str
    keycloak_required_scope: str
    keycloak_required_azp: str


settings = Settings()
