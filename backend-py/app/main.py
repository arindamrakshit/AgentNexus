from fastapi import FastAPI, WebSocket, WebSocketDisconnect
from fastapi.middleware.cors import CORSMiddleware

from app.api.v1.router import router as v1_router
from app.core.config import settings
from app.db.session import Base, engine
from app.websocket.manager import ws_manager

if settings.postgres_url.startswith("sqlite"):
    Base.metadata.create_all(bind=engine)

app = FastAPI(
    title="AgentNexus API",
    version="2.0.0",
    description="Enterprise AI Agent Communication & 3-Stage Semantic Routing Platform (FastAPI + pgvector + Redis Streams + Celery)",
)

origins = [o.strip() for o in settings.cors_allowed_origins.split(",") if o.strip()]
app.add_middleware(
    CORSMiddleware,
    allow_origins=origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Mount canonical /api/v1 AND compatibility /api routes for existing React frontend
app.include_router(v1_router, prefix="/api/v1")
app.include_router(v1_router, prefix="/api")


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok", "service": settings.app_name}


@app.get("/health/ready")
def health_ready() -> dict[str, str]:
    return {"status": "ready", "service": settings.app_name}


@app.websocket("/ws/notifications")
async def websocket_notifications(websocket: WebSocket):
    await ws_manager.connect(websocket)
    try:
        while True:
            await websocket.receive_text()
    except WebSocketDisconnect:
        ws_manager.disconnect(websocket)
