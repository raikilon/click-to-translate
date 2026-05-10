from pydantic import BaseModel, Field


class LemmatizationRequest(BaseModel):
    language: str = Field(min_length=2, max_length=5)
    text: str = Field(min_length=1)


class LemmatizationResponse(BaseModel):
    result: str
