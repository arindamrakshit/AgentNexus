from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    app_name: str = "AgentNexus Python API"
    postgres_url: str = "postgresql+psycopg://agentnexus:agentnexus@localhost:5432/agentnexus"
    redis_url: str = "redis://localhost:6379/0"
    rabbitmq_url: str = "amqp://agentnexus:agentnexus@localhost:5672//"
    cors_allowed_origins: str = "http://localhost:5173,http://localhost:3000,https://agent-nexus-ruddy.vercel.app"
    webhook_hmac_secret: str = "change-me-in-production"

    openai_api_key: str = ""
    openai_embedding_model: str = "text-embedding-3-small"
    openai_chat_model: str = "gpt-4o-mini"
    cohere_api_key: str = ""
    cohere_rerank_model: str = "rerank-english-v3.0"
    rerank_threshold: float = 0.75


settings = Settings()
