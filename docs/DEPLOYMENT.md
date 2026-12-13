# AgentNexus — Deployment Guide

## Frontend (Vercel)
- Root Directory: `frontend`
- Build Command: `npm run build`
- Output Directory: `dist`
- SPA Rewrite: [`frontend/vercel.json`](../frontend/vercel.json)
- Environment Variable: `VITE_API_BASE` (public URL of the FastAPI backend)

## Backend + Workers + Infrastructure (Docker / Linux)
- Run PostgreSQL (`pgvector/pgvector:pg16`), Redis (`redis:7-alpine`), and RabbitMQ (`rabbitmq:3-management-alpine`) via [`docker-compose.pgvector.yml`](../docker-compose.pgvector.yml).
- Run FastAPI with `uvicorn app.main:app --host 0.0.0.0 --port 8000` and Celery workers on Linux containers.
- Configure production secrets (`POSTGRES_URL`, `REDIS_URL`, `RABBITMQ_URL`, `WEBHOOK_HMAC_SECRET`, `OPENAI_API_KEY`, `COHERE_API_KEY`) via environment variables; never commit `.env`.
