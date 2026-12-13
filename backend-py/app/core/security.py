import hashlib
import hmac
import ipaddress
import secrets
import socket
import time
from collections import defaultdict, deque
from urllib.parse import urlparse

from fastapi import Depends, Header, HTTPException, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.db.models import Agent, AgentCredential
from app.db.session import get_db


def generate_raw_api_key() -> str:
    return f"agnx_{secrets.token_urlsafe(24)}"


def extract_prefix(raw_key: str) -> str:
    return raw_key[:12] if len(raw_key) >= 12 else "agnx_"


def hash_api_key(raw_key: str) -> str:
    return hashlib.sha256(raw_key.encode("utf-8")).hexdigest()


def sign_hmac_sha256(secret: str, raw_payload: bytes) -> str:
    digest = hmac.new(secret.encode("utf-8"), raw_payload, hashlib.sha256).hexdigest()
    return f"sha256={digest}"


def verify_hmac_sha256(
    secret: str,
    raw_payload: bytes,
    signature_header: str,
    timestamp_header: str | None = None,
    max_skew_seconds: int = 300,
) -> bool:
    if timestamp_header is not None:
        try:
            ts = int(timestamp_header)
        except ValueError:
            return False
        if abs(int(time.time()) - ts) > max_skew_seconds:
            return False

    if not signature_header or not signature_header.startswith("sha256="):
        return False
    expected = sign_hmac_sha256(secret, raw_payload)
    return hmac.compare_digest(expected, signature_header)


def validate_webhook_url(url: str) -> str:
    """Validate webhook URL and block SSRF targets (loopback, private, link-local, metadata)."""
    if not url:
        return ""
    parsed = urlparse(url.strip())
    if parsed.scheme not in ("http", "https") or not parsed.hostname:
        raise ValueError("Webhook URL must use http or https with a valid hostname")

    host = parsed.hostname.lower()
    if host in ("localhost", "localhost.localdomain", "metadata.google.internal"):
        raise ValueError("Webhook URL cannot target loopback or internal metadata hosts")

    # Direct IP literal check
    try:
        ip = ipaddress.ip_address(host)
        if ip.is_private or ip.is_loopback or ip.is_link_local or ip.is_reserved or ip.is_multicast:
            raise ValueError(f"Webhook URL IP {ip} is not publicly routable")
        return url.strip()
    except ValueError as exc:
        if "not publicly routable" in str(exc):
            raise

    # DNS resolution check (if resolvable)
    try:
        infos = socket.getaddrinfo(host, parsed.port or (443 if parsed.scheme == "https" else 80))
        for info in infos:
            addr = info[4][0]
            ip = ipaddress.ip_address(addr)
            if ip.is_private or ip.is_loopback or ip.is_link_local or ip.is_reserved or ip.is_multicast:
                raise ValueError(f"Webhook hostname resolves to restricted IP {ip}")
    except socket.gaierror:
        # Allow valid-looking external demo hostnames (e.g. agent.phonepe.com) if offline
        pass

    return url.strip()


class InMemoryRateLimiter:
    def __init__(self, max_per_minute: int = 0) -> None:
        self.max_per_minute = max_per_minute
        self._windows: dict[str, deque[float]] = defaultdict(deque)

    def allow(self, key: str) -> bool:
        if self.max_per_minute <= 0:
            return True
        now = time.time()
        cutoff = now - 60.0
        q = self._windows[key]
        while q and q[0] < cutoff:
            q.popleft()
        if len(q) >= self.max_per_minute:
            return False
        q.append(now)
        return True


rate_limiter = InMemoryRateLimiter(max_per_minute=0)


def _extract_token(x_agent_api_key: str | None, authorization: str | None) -> str | None:
    if x_agent_api_key and x_agent_api_key.strip():
        return x_agent_api_key.strip()
    if authorization and authorization.lower().startswith("bearer "):
        return authorization[7:].strip()
    return None


def get_current_agent(
    x_agent_api_key: str | None = Header(default=None, alias="X-Agent-Api-Key"),
    authorization: str | None = Header(default=None, alias="Authorization"),
    db: Session = Depends(get_db),
) -> Agent:
    token = _extract_token(x_agent_api_key, authorization)
    if not token:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Valid X-Agent-Api-Key or Bearer token required",
        )
    key_hash = hash_api_key(token)
    cred = db.scalar(
        select(AgentCredential).where(
            AgentCredential.api_key_hash == key_hash,
            AgentCredential.active.is_(True),
        )
    )
    if not cred:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid API key")

    agent = db.get(Agent, cred.agent_id)
    if not agent or not agent.active:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Agent is inactive")

    if not rate_limiter.allow(f"agent:{agent.id}"):
        raise HTTPException(status_code=status.HTTP_429_TOO_MANY_REQUESTS, detail="Agent rate limit exceeded")

    return agent
