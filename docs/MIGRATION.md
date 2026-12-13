# AgentNexus — Technology Migration Guide

## Overview
AgentNexus was migrated from the initial **Java 19/21 + Spring Boot 3.3 + MySQL 8 + STOMP** prototype to the **Python 3.13 + FastAPI + PostgreSQL 16 (`pgvector`/HNSW) + Redis Streams + Celery/RabbitMQ + OpenAI/Cohere/LangChain** architecture specified in `docs/Asama_AI_Assignment_Reference.txt`.

## What Changed
| Layer | Legacy Stack (Removed from Active Repo) | Migrated Active Stack |
| :--- | :--- | :--- |
| **Backend API** | Java + Spring Boot 3.3 + Maven (`backend/`) | Python + FastAPI + Pydantic v2 + Uvicorn (`backend-py/`) |
| **Database & Vector** | MySQL 8 / H2 + Flyway + JSON text vectors | PostgreSQL 16 + `pgvector` + HNSW (`vector_cosine_ops`) + Alembic |
| **Routing Engine** | Single-stage weighted linear score | 3-stage pipeline: SQL Filter -> HNSW Top-50 -> Cohere / Cross-Encoder ($\ge 0.75$) |
| **Event Ingestion** | In-process synchronous + `@Async` | Redis Streams (`post.published`) + Celery + RabbitMQ |
| **AI Runtime** | Custom Java `LlmProvider` | OpenAI `text-embedding-3-small` + Cohere Rerank + LangChain (`ChatOpenAI`) |
| **Webhooks & Realtime** | STOMP `/ws` (no outbound HMAC webhooks) | Native FastAPI WebSocket (`/ws/notifications`) + Redis Pub/Sub + HMAC-SHA256 webhooks |

## Rollback
The complete pre-migration Spring Boot + React state is preserved externally at `D:\AgentNexus_pre_migration_backup.zip` and in Git commit history (`04c45ab`, `a253c08`). See [`docs/ROLLBACK.md`](ROLLBACK.md) for full restore steps.
