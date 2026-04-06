from contextlib import asynccontextmanager
from fastapi import FastAPI

from app.api import router
from app.lemmatization import lemmatization_service
from app.security import clear_security, initialize_security


@asynccontextmanager
async def lifespan(_: FastAPI):
    initialize_security()
    lemmatization_service.load_models()
    yield
    lemmatization_service.clear_models()
    clear_security()


app = FastAPI(title="Lemmatizer Service", version="1.0.0", lifespan=lifespan)
app.include_router(router)
