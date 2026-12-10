# ADR-001 — SCRUM-82 Camunda / Backend integration

- Status: Proposed, pending execution and reviewer Liêm
- Task: SCRUM-82 / S1-ST-25 / Sprint 1; dependency SCRUM-81 (ST-24); parent SCRUM-57
- References to reconcile during review: RFP CAM-03–08, CAT-01–06, Annex H (full source not available for this add-on)

## Context and decision
Reuse SCRUM-81 Java Spring Boot and local Camunda REST v2, adding a profile and separate process definitions. REST polling is intentionally simple for POC; evaluate the supported Camunda Java Client and Spring Boot integration for later scope. Camunda owns orchestration state, jobs and incidents. Backend owns validation, business logic, authorization and transitions. PostgreSQL owns official business results and decisions. A workflow Completed status or resultPersisted flag is not a business approval or Verified Closed. No financial side effect, journal posting or bank data.

## Transaction and duplicate delivery
No shared atomic transaction with Camunda. Worker commits PostgreSQL first and sends Complete afterwards. One stable operationId identifies a single logical effect. PRIMARY KEY plus INSERT ON CONFLICT DO NOTHING protects even concurrent inserts. The same DB transaction checks exceptionId and result; a mismatch fails rather than acknowledging an unrelated operation. In this POC, inserting the row is the entire mock effect; no guarantee for external calls. A commit outcome can be unknown; redelivery looks up the durable row. If Complete outcome is unknown, log uncertainty, avoid blindly issuing Fail and reconcile engine state. Job timeout may deliver the same job again without reducing retries; overlapping workers and stale completion commands are risks. Do not claim exactly-once delivery.

## Retry and incident
Initial retries=3; Fail sets remaining retries to previous minus 1 (floor 0), backoff 5000 ms, activation timeout 30000 ms. Technical failure at zero creates incident. Network command failure/timeout can leave state unknown. Polling is single-threaded and fixed delay in POC; production needs bounded backpressure/recovery and monitoring. For recovery diagnose, fix root cause, verify DB row, record operator and reason, restore retry and resolve via authorized Operate account. POC testMode edit is a mock fault switch only. No incident operator gains approval rights or permission to skip Maker–Checker. No business variable editing as substitute for approval.

## Data and security
Variables: operationId, exceptionId, testMode (mock only), resultPersisted (hint). No sensitive evidence or credentials in variables/logs. Loopback-only demo UI is not authentication; never expose it to a network. Separate credentials/permissions for real worker, deployer, human user, incident operator later. Secrets from environment only. PostgreSQL password not committed. Mock IDs validated.

## Versions and license
Target Camunda 8.8.47 (verify topology), PostgreSQL image postgres:16.6 (local POC pin, not a production recommendation), Java 21 target, existing Spring Boot/Maven versions (record actual). New BPMN IDs protect prior deployment; record deployment version and key, avoid blind redeploy; existing instances stay on their deployed version unless migrated. Review patch/security support, compatible SDK and upgrade policy before wider use. Camunda 8.8 compiled components have proprietary non-production/enterprise license terms; confirm permitted DEV, TEST, UAT/CAT and Production environments with license owner. No authorization inferred from ability to start Docker. See https://docs.camunda.io/docs/8.8/reference/licenses/ and https://docs.camunda.io/docs/8.8/components/concepts/job-workers/.

## Alternatives and limitations
Rejected completing before DB commit (can lose official result), and application-only check-then-insert (races). Direct JDBC chosen to avoid changing SCRUM-81 datasource auto-configuration; later align with existing backend transaction/migration practices. No complete outbox/inbox, full reconciliation workflow, process-state reconciliation scheduler, external side effects, HA, authorization proof, performance or CAT testing. Future scope: transactional outbox/inbox, operation-key lifecycle/version/payload contract, DB/engine reconciliation, audit, IAM, concurrent and crash fault testing, runbook, monitoring, migrations and patch policy. Timeout redelivery not bounded by retries; operational controls required. No CAT/production acceptance.
