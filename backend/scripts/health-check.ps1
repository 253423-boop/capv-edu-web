param([string]$BaseUrl = "http://localhost:8080/api/v1")

$response = Invoke-RestMethod -Uri "$BaseUrl/health" -Method Get
$response | ConvertTo-Json -Depth 10
if (-not $response.success) {
  throw "La API respondió, pero el health check no fue exitoso."
}
