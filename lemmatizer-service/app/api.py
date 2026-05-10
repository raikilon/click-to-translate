from fastapi import APIRouter, Depends

from app.lemmatization import lemmatization_service
from app.models import LemmatizationRequest, LemmatizationResponse
from app.security import validate_access_token


router = APIRouter()


@router.get("/health/live")
async def live() -> dict[str, str]:
    return {"status": "UP"}


@router.get("/health/ready")
async def ready() -> dict[str, object]:
    return {"status": "UP", "languages": lemmatization_service.ready_languages()}


@router.post("/api/v1/lemmatizations", response_model=LemmatizationResponse)
async def lemmatize(request: LemmatizationRequest, _: dict = Depends(validate_access_token)) -> LemmatizationResponse:
    result = lemmatization_service.lemmatize(request.language, request.text)
    return LemmatizationResponse(result=result)
