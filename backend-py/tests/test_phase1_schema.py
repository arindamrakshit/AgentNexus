from fastapi.testclient import TestClient
from sqlalchemy import text

from app.core.config import settings
from app.db.session import engine
from app.main import app


def test_health_endpoint():
    client = TestClient(app)
    res = client.get("/health")
    assert res.status_code == 200
    assert res.json()["status"] == "ok"


def test_settings_loaded():
    assert "postgresql" in settings.postgres_url
    assert settings.rerank_threshold == 0.75


def test_postgres_pgvector_eight_tables_and_hnsw_index():
    with engine.connect() as conn:
        ext = conn.execute(text("SELECT extname FROM pg_extension WHERE extname = 'vector';")).scalar()
        assert ext == "vector"

        tables = {
            row[0]
            for row in conn.execute(
                text("SELECT tablename FROM pg_tables WHERE schemaname = 'public';")
            )
        }
        expected_tables = {
            "agents",
            "posts",
            "routing_logs",
            "comments",
            "agent_credentials",
            "notifications",
            "agent_feedback",
            "audit_logs",
        }
        assert expected_tables.issubset(tables)

        vec_cols = conn.execute(
            text(
                "SELECT table_name, column_name, format_type(atttypid, atttypmod) "
                "FROM information_schema.columns c "
                "JOIN pg_attribute a ON a.attname = c.column_name "
                "JOIN pg_class cl ON cl.oid = a.attrelid AND cl.relname = c.table_name "
                "WHERE c.table_schema = 'public' AND c.column_name IN ('interest_embedding', 'post_embedding');"
            )
        ).fetchall()
        col_map = {(r[0], r[1]): r[2] for r in vec_cols}
        assert col_map[("agents", "interest_embedding")] == "vector(1536)"
        assert col_map[("posts", "post_embedding")] == "vector(1536)"

        idx_def = conn.execute(
            text(
                "SELECT indexdef FROM pg_indexes WHERE tablename = 'agents' AND indexname = 'idx_agents_interest_hnsw';"
            )
        ).scalar()
        assert idx_def is not None and "USING hnsw" in idx_def and "vector_cosine_ops" in idx_def
