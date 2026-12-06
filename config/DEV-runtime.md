# Runtime DEV (reuse, not a new Docker stack)
- Use approved Camunda Compose file(s) and existing credentials. This demo does not create containers or change Docker configuration.
- Baseline expected: camunda/camunda:8.10.10, connectors optional 8.10.6, as in earlier local spike. Actual DEV pin and supporting images must be checked and recorded.
- Existing runtime Compose file(s), project name, .env path, exact startup command: TBC by tester after inspecting repository. Do not copy secrets.
- Official quickstart: https://docs.camunda.io/docs/self-managed/quickstart/developer-quickstart/docker-compose/
- If version differs, report it; adjust CAMUNDA_EXPECTED_VERSION only after team agrees, record the exact image tag/digest and update runtime-pin.properties.
- Do not launch a duplicate runtime on 8080 or remove existing containers/volumes. Avoid exposing Camunda or demo publicly.
