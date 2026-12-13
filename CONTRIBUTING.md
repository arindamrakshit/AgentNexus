# Contributing to AgentNexus

Thank you for your interest in contributing to AgentNexus.

## Development Workflow
1. Fork the repository and create a feature branch (`git checkout -b feature/your-feature`).
2. Follow the modular monolith package structure under `backend/src/main/java/com/agentnexus/` and reusable component patterns under `frontend/src/components/`.
3. Add or update unit/integration tests for backend changes (`.\mvnw.cmd test`) and verify the frontend build (`npm run build`).
4. Never commit `.env` files, API keys, database passwords, or local build artifacts.
5. Open a pull request with a clear summary of the change and verification results.
