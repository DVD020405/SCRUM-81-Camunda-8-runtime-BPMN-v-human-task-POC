# SCRUM-82 test cases / evidence

All cases NOT RUN initially. Record tester, date, topology version, deployment version/key, processInstanceKey, operationId, actual result, PASS/FAIL/BLOCKED and evidence path. Use fresh IDs each run except intentional duplicate scenarios. Do not mark PASS from expected log examples.

| ID | Scenario | Inputs (example) | Expected | Evidence | Status |
|---|---|---|---|---|---|
| TC01 | Success | OP-001 EX-001 success | Completed, DB count=1; DB_COMMITTED then JOB_COMPLETED | worker log, Operate, DB | NOT RUN |
| TC02 | Transient error | OP-002 EX-002 transient_error | Fail 3→2, backoff >=5s, complete, DB=1 | timestamped log, DB, Operate | NOT RUN |
| TC03 | Exhaust retries | OP-003 EX-003 permanent_error | 3→2→1→0, incident, DB=0 | log, incident screenshot, DB | NOT RUN |
| TC04 | Commit then no ACK | OP-004 EX-004 after_commit_failure | DB=1 while active, same jobKey delivered again with retries=3, DUPLICATE_SKIPPED then complete, DB=1 unchanged | before/after DB, log, Operate | NOT RUN |
| TC05 | Incident recovery | same instance TC03, edit mock testMode to success, authorized retry | same instance completes, DB=1 | before/after, log, operator record | NOT RUN |
| TC06 | Duplicate logical operation | two instances same fresh OP-006 EX-006 success | both complete, only one row | both instance keys, log, DB | NOT RUN |
| TC07 | Backoff | TC02 or TC03 log | compare accepted failure and next activation timestamps, approx 5s or more; no busy retry | timestamped log | NOT RUN |
| TC08 | Conflicting operation ID | existing OP-006 with EX-DIFFERENT success | OPERATION_ID_CONFLICT, incident; original row unchanged | log, DB, Operate | NOT RUN |
| TC09 | Integrated human + worker | OP-009 EX-009 success, integrated workflow | before claim/complete no row; after complete worker runs, DB=1, process completed | Tasklist, Operate, DB, log | NOT RUN |
| TC10 | Regression SCRUM-81 | original UI and BPMN | old Human Task start/claim/complete still works | old UI screenshots, keys | NOT RUN |

## Evidence index template
| TC | Tester / date | Instance key | Operation ID | Actual result | Evidence path | Status |
|---|---|---|---|---|---|---|
| | | | | | | NOT RUN |

TC04: before start verify DB count 0; after SIMULATED_ACK_LOSS capture DB row and active engine state; after ~30s timeout capture same jobKey, DUPLICATE_SKIPPED and completion; verify original createdAt unchanged. If first insertion already exists, the mock loss will not trigger. Use a fresh operationId.
