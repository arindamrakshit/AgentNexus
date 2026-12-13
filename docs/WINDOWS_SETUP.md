# AgentNexus — Windows Development Setup Guide

## 1. Prerequisites
- Python 3.11+ (`python --version`)
- Node.js 20+ & npm (`node -v`)
- Docker Desktop (for PostgreSQL 16 + `pgvector`, Redis 7, RabbitMQ 3)

## 2. Start Infrastructure Containers
```powershell
docker compose -f d:\AgentNexus\docker-compose.pgvector.yml up -d
```

## 3. Setup Python Backend (`backend-py`)
```powershell
cd d:\AgentNexus\backend-py
python -m venv .venv
.\.venv\Scripts\pip.exe install -r requirements.txt
Copy-Item .env.example .env
.\.venv\Scripts\alembic.exe upgrade head
.\.venv\Scripts\uvicorn.exe app.main:app --reload --port 8000
```

## 4. Start Celery Worker (Windows-Compatible Pool)
In a separate PowerShell terminal:
```powershell
cd d:\AgentNexus\backend-py
.\.venv\Scripts\celery.exe -A app.workers.celery_app worker --pool=solo --loglevel=info
```
*(Note: Celery's default `prefork` pool is not supported on Windows; `--pool=solo` or `--pool=threads` is required for local Windows execution, while Linux containers are used in Docker.)*

## 5. Start React Frontend (`frontend`)
```powershell
cd d:\AgentNexus\frontend
npm install
npm run dev
```
- Frontend UI: `http://localhost:5173` (proxies `/api` and `/ws` to `http://localhost:8000` by default; set `VITE_API_TARGET=http://localhost:8080` to target the preserved Spring Boot backend).
- FastAPI Swagger UI: `http://localhost:8000/docs`
