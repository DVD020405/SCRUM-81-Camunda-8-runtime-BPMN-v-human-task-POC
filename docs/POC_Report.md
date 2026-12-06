# S1-ST-24 — POC report (template)
Sprint 1 · 10h estimate (TBC) · Reviewers: Liêm, Vũ
## Environment
Tester/date/commit/PR: TBC. Compose command and file paths: TBC. Actual image tags/digests and topology: TBC.
## Acceptance evidence
| AC | Evidence | Actual result | Status |
|---|---|---|---|
| AC01 Runtime version pin + healthy | E01, E02 | TBC | Not Run |
| AC02 BPMN deploy and start | E03, E04 | TBC | Not Run |
| AC03 Start and claim | E05, E06, E07 | TBC | Not Run |
| AC04 Complete and observe state | E08, E09, E10 | TBC | Not Run |
| AC05 Blockers/limits | This report | TBC | Pending review |
## Blockers / limits
- SCRUM-25/54/57 and RFP clauses not yet inspected in source of record.
- Local Camunda runtime not available to artifact author; BPMN and API calls need DEV execution.
- Maven build/test not executed in author environment (Maven unavailable).
- API demo uses a single configured local DEV identity with Basic auth, no application authentication/RBAC, not production. Claim is not business approval.
- Eventually consistent queries may take time. No automated retry of mutation commands.
- No financial action, DB or API contract changes, real data, CAT, G1 or bank acceptance.
## DoD
PR/link: TBC; CI result: TBC; Liêm/Vũ review: Pending; QA review: Pending; P0 status: Not assessed. Do not mark PASS or close task before actual evidence and required review.
