# AgentNexus — Pre-Migration Rollback Procedure

## Backup Location
- **External Archive**: `D:\AgentNexus_pre_migration_backup.zip` (includes all committed Git history, `.git/`, and all uncommitted workspace files, excluding regenerable `node_modules/`, `target/`, and `dist/`).

## Rollback Steps (Restore Spring Boot + React State)

1. **Stop Python/PostgreSQL/Redis/RabbitMQ services** (if running):
   ```powershell
   docker compose -f d:\AgentNexus\docker-compose.pgvector.yml down
   ```
2. **Verify or restore `backend/` and `frontend/`**:
   - Because `backend/` is preserved untouched during migration, you can simply remove `backend-py/` and `docker-compose.pgvector.yml` if you want to revert to the Spring Boot stack:
     ```powershell
     Set-Location d:\AgentNexus
     Remove-Item -Recurse -Force backend-py
     Remove-Item -Force docker-compose.pgvector.yml
     ```
   - Or, to perform a full restore from the external backup archive:
     ```powershell
     Expand-Archive -Path D:\AgentNexus_pre_migration_backup.zip -DestinationPath D:\AgentNexus_restored -Force
     ```
3. **Run the preserved Spring Boot backend & React frontend**:
   ```powershell
   cd d:\AgentNexus\backend
   .\mvnw.cmd spring-boot:run
   ```
   ```powershell
   cd d:\AgentNexus\frontend
   npm install
   npm run dev
   ```
