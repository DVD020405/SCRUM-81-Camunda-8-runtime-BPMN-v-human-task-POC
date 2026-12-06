$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
if (-not $env:CAMUNDA_USERNAME) { $env:CAMUNDA_USERNAME = 'demo' }
if (-not $env:CAMUNDA_PASSWORD) {
    $credential = Get-Credential -UserName $env:CAMUNDA_USERNAME -Message 'Enter local Camunda DEV credentials'
    if (-not $credential) { throw 'Credentials required' }
    $env:CAMUNDA_USERNAME = $credential.UserName
    $env:CAMUNDA_PASSWORD = $credential.GetNetworkCredential().Password
}
New-Item -ItemType Directory -Force evidence/logs | Out-Null
try {
    mvn spring-boot:run 2>&1 | Tee-Object -FilePath evidence/logs/java-runtime.log
    if ($LASTEXITCODE -ne 0) { throw "Maven exited $LASTEXITCODE" }
} finally { Remove-Item Env:CAMUNDA_PASSWORD -ErrorAction SilentlyContinue }
