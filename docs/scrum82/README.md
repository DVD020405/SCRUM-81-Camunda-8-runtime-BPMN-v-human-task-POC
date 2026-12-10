# SCRUM-82 add-on — installation

Merge into existing SCRUM-81 Maven root (do not create a nested Maven project). Do not replace existing pom.xml, application.yml or index.html. Copy all files in this archive preserving relative paths. New profile `scrum82` activates worker and API; normal run leaves them inactive. Package assumes the application scans `com.bankai15.poc` (check application main class). If not, adapt package/component scan. Existing Spring Web dependency required. Add PostgreSQL JDBC dependency inside existing `<dependencies>` (only if not already present):

```xml
<dependency>
  <groupId>org.postgresql</groupId>
  <artifactId>postgresql</artifactId>
  <scope>runtime</scope>
</dependency>
```

Spring Boot parent manages driver version; check effective POM. Direct JDBC avoids adding starter-jdbc/autoconfig dependency to the old project. Keep old Java/Spring Boot versions unless compatibility requires adjustment. Stop existing backend before new run.

PowerShell from original project root after starting existing Camunda and verifying `curl.exe --noproxy "*" -i http://127.0.0.1:8088/v2/topology`:

```powershell
$env:SCRUM82_DB_PASSWORD = Read-Host 'Enter local POC database password'
docker compose -f docker/scrum82/compose.yml up -d
docker compose -f docker/scrum82/compose.yml ps
$env:CAMUNDA_BASE_URL = 'http://127.0.0.1:8088/v2'
# If Basic Auth is enabled, set CAMUNDA_USERNAME and CAMUNDA_PASSWORD in this shell.
mvn clean test
New-Item -ItemType Directory -Force evidence/scrum82 | Out-Null
mvn spring-boot:run '-Dspring-boot.run.profiles=scrum82' 2>&1 | Tee-Object -FilePath evidence/scrum82/worker.log
```

Open http://localhost:8091/scrum82.html, check health, select Worker only, deploy, start a test. Read DB and process separately. Use fresh mock IDs. Integrated flow additionally requires Tasklist claim/complete. See Test-Cases.md. Runtime authentication and authorization depend on local configuration; do not bypass permissions. UI/API are local POC only, no incident endpoint exposed. Operate recovery is performed by authorized operator.

PostgreSQL SQL check:
```powershell
docker exec -it scrum82-postgres psql -U scrum82_user -d scrum82_poc
```
```sql
SELECT * FROM mock_results WHERE operation_id = 'OP-004';
SELECT COUNT(*) FROM mock_results WHERE operation_id = 'OP-004';
```

Compose initializes schema only with new volume. Keep original password for an existing volume; do not use down -v if evidence must be preserved. Stop backend Ctrl+C; `docker compose -f docker/scrum82/compose.yml stop` keeps data. Normal `mvn spring-boot:run` runs old POC without new profile. Add `evidence/scrum82/*.log`, `.env`, `target/` to existing .gitignore if appropriate; share sanitized evidence only.

Validation: BPMN XML checked for well-formedness, references and intended task definitions; Java/Spring runtime build and end-to-end Camunda/DB tests require local project (not available when generating). No CAT/production acceptance.
