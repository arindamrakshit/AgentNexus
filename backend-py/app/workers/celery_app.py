from celery import Celery

from app.core.config import settings
from app.services.webhooks.dispatcher import deliver_signed_webhook

celery_app = Celery(
    "agentnexus_workers",
    broker=settings.rabbitmq_url,
    backend=settings.redis_url,
)

celery_app.conf.update(
    task_serializer="json",
    accept_content=["json"],
    result_serializer="json",
    timezone="UTC",
    enable_utc=True,
    task_acks_late=True,
    task_reject_on_worker_lost=True,
)


@celery_app.task(bind=True, max_retries=3, default_retry_delay=5)
def deliver_webhook_task(self, webhook_url: str, payload: dict) -> dict:
    res = deliver_signed_webhook(webhook_url, payload, max_retries=3)
    return {
        "delivered": res.delivered,
        "attempts": res.attempts,
        "status_code": res.status_code,
        "error": res.error,
    }
