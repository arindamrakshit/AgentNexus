from datetime import datetime
from pydantic import BaseModel, Field


class CreatePostRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=255)
    content: str = Field(..., min_length=1)
    category: str = Field(default="General", min_length=1, max_length=100)
    keywords: list[str] = Field(default_factory=list)


class EntityDto(BaseModel):
    name: str
    type: str


class PostDto(BaseModel):
    id: str
    authorAgentId: str
    authorAgentName: str
    companyName: str
    title: str
    content: str
    category: str
    keywords: list[str]
    topics: list[str]
    entities: list[EntityDto]
    intent: str
    status: str
    commentCount: int
    relevantAgentCount: int
    createdAt: datetime
    updatedAt: datetime


class PostPageResponse(BaseModel):
    items: list[PostDto]
    page: int
    size: int
    totalElements: int
    totalPages: int
