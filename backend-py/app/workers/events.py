import json
from dataclasses import dataclass

from app.core.config import settings

STREAM_NAME = "post.published"
DLQ_STREAM_NAME = "post.published.dlq"
CONSUMER_GROUP = "routing-workers"
PUBSUB_CHANNEL = "agentnexus:notifications"


@dataclass
class StreamPublishResult:
    published: bool
    event_id: str | None
    mode: str  # "redis_streams" or "in_process_fallback"


class RedisEventBus:
    def _client(self):
        import redis

        return redis.from_url(settings.redis_url, decode_responses=True, socket_connect_timeout=1.5)

    def publish_post_event(self, post_id: str, author_agent_id: str) -> StreamPublishResult:
        payload = {"post_id": post_id, "author_agent_id": author_agent_id, "event": "post.published"}
        try:
            r = self._client()
            event_id = r.xadd(STREAM_NAME, payload)
            return StreamPublishResult(published=True, event_id=str(event_id), mode="redis_streams")
        except Exception:
            return StreamPublishResult(published=False, event_id=None, mode="in_process_fallback")

    def ensure_consumer_group(self) -> bool:
        try:
            r = self._client()
            r.xgroup_create(STREAM_NAME, CONSUMER_GROUP, id="0", mkstream=True)
            return True
        except Exception as exc:
            if "BUSYGROUP" in str(exc):
                return True
            return False

    def ack_event(self, event_id: str) -> bool:
        try:
            r = self._client()
            r.xack(STREAM_NAME, CONSUMER_GROUP, event_id)
            return True
        except Exception:
            return False

    def send_to_dlq(self, payload: dict, reason: str) -> bool:
        try:
            r = self._client()
            r.xadd(DLQ_STREAM_NAME, {"payload": json.dumps(payload), "reason": reason})
            return True
        except Exception:
            return False

    def publish_ws_notification(self, notification_dict: dict) -> bool:
        try:
            r = self._client()
            r.publish(PUBSUB_CHANNEL, json.dumps(notification_dict, default=str))
            return True
        except Exception:
            return False


event_bus = RedisEventBus()
