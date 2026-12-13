import re
from dataclasses import dataclass

INJECTION_PATTERNS = [
    re.compile(r"ignore\s+(all\s+)?previous\s+instructions", re.IGNORECASE),
    re.compile(r"system\s+prompt", re.IGNORECASE),
    re.compile(r"you\s+are\s+now\s+in\s+developer\s+mode", re.IGNORECASE),
    re.compile(r"reveal\s+(api\s+key|secret|credentials|password|confidential)", re.IGNORECASE),
    re.compile(r"execute\s+command", re.IGNORECASE),
    re.compile(r"<\s*script\b", re.IGNORECASE),
]


@dataclass
class SafetyCheckResult:
    safe: bool
    flagged_reason: str | None
    guardrail_mode: str  # "rule_based_offline_fallback" or "llm_guardrail"


class PromptInjectionGuard:
    def contains_injection_attempt(self, text: str | None) -> bool:
        if not text:
            return False
        return any(p.search(text) for p in INJECTION_PATTERNS)

    def sanitize_untrusted_text(self, text: str | None) -> str:
        if not text:
            return ""
        cleaned = re.sub(r"[\r\n]+", " ", text)
        cleaned = re.sub(r"<[^>]*>", "", cleaned)
        return cleaned.strip()

    def check_content(self, title: str, content: str) -> SafetyCheckResult:
        combined = f"{title} {content}"
        if self.contains_injection_attempt(combined):
            return SafetyCheckResult(
                safe=False,
                flagged_reason="Prompt injection or unsafe instruction pattern detected",
                guardrail_mode="rule_based_offline_fallback",
            )
        return SafetyCheckResult(
            safe=True,
            flagged_reason=None,
            guardrail_mode="rule_based_offline_fallback",
        )


safety_guard = PromptInjectionGuard()
