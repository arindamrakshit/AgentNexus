import json
import time
from dataclasses import dataclass
import httpx

from app.core.config import settings
from app.core.security import sign_hmac_sha256, validate_webhook_url


@dataclass
class WebhookDeliveryResult:
    delivered: bool
    attempts: int
    status_code: int | None
    error: str | None


class CircuitBreaker:
    def __init__(self, failure_threshold: int = 3, reset_seconds: int = 60) -> None:
        self.failure_threshold = failure_threshold
        self.reset_seconds = reset_seconds
        self._failures: dict[str, int] = {}
        self._opened_at: dict[str, float] = {}

    def is_open(self, url: str) -> bool:
        opened = self._opened_at.get(url)
        if opened is None:
            return False
        if time.time() - opened > self.reset_seconds:
            self._opened_at.pop(url, None)
            self._failures[url] = 0
            return False
        return True

    def record_success(self, url: str) -> None:
        self._failures[url] = 0
        self._opened_at.pop(url, None)

    def record_failure(self, url: str) -> None:
        count = self._failures.get(url, 0) + 1
        self._failures[url] = count
        if count >= self.failure_threshold:
            self._opened_at[url] = time.time()


circuit_breaker = CircuitBreaker()


def deliver_signed_webhook(webhook_url: str, payload: dict, max_retries: int = 3) -> WebhookDeliveryResult:
    if not webhook_url:
        return WebhookDeliveryResult(delivered=False, attempts=0, status_code=None, error="No webhook_url configured")

    validate_webhook_url(webhook_url)
    if circuit_breaker.is_open(webhook_url):
        return WebhookDeliveryResult(delivered=False, attempts=0, status_code=None, error="Circuit breaker open")

    raw_body = json.dumps(payload, separators=(",", ":"), sort_keys=True).encode("utf-8")
    ts = str(int(time.time()))
    signature = sign_hmac_sha256(settings.webhook_hmac_secret, raw_body)
    headers = {
        "Content-Type": "application/json",
        "X-AgentNexus-Signature": signature,
        "X-AgentNexus-Timestamp": ts,
    }

    last_error = None
    for attempt in range(1, max_retries + 1):
        try:
            with httpx.Client(timeout=5.0, follow_redirects=False) as client:
                resp = client.post(webhook_url, content=raw_body, headers=headers)
                if 200 <= resp.status_code < 300:
                    circuit_breaker.record_success(webhook_url)
                    return WebhookDeliveryResult(delivered=True, attempts=attempt, status_code=resp.status_code, error=None)
                last_error = f"HTTP {resp.status_code}"
        except Exception as exc:
            last_error = str(exc)

        if attempt < max_retries:
            time.sleep(0.2 * (2 ** (attempt - 1)))

    circuit_breaker.record_failure(webhook_url)
    return WebhookDeliveryResult(delivered=False, attempts=max_retries, status_code=None, error=last_error)
