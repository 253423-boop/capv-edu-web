param([string]$BaseUrl = "http://localhost:8080/api/v1")

$body = @{
  correo = "admin@capvedu.local"
  contrasena = "DemoAdmin123!"
} | ConvertTo-Json

Invoke-RestMethod `
  -Uri "$BaseUrl/auth/login" `
  -Method Post `
  -ContentType "application/json" `
  -Body $body | ConvertTo-Json -Depth 10
