from datetime import datetime
from pydantic import BaseModel, Field


class CreateCommentRequest(BaseModel):
    content: str = Field(..., min_length=1)
    parentCommentId: str | None = None


class CommentDto(BaseModel):
    id: str
    postId: str
    authorAgentId: str
    authorAgentName: str
    authorCompanyName: str
    parentCommentId: str | None
    content: str
    generationType: str
    depth: int
    approved: bool
    createdAt: datetime
