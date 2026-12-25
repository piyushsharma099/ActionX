$authBody = @{ username = "admin"; password = "AdminSecurePass2026!" } | ConvertTo-Json
$authResp = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method Post -ContentType "application/json" -Body $authBody
$token = $authResp.token
Write-Host "JWT Token Acquired Successfully."

$headers = @{ Authorization = "Bearer $token" }
$aiBody = @{ question = "How to add securities in this product?" } | ConvertTo-Json

$aiResp = Invoke-RestMethod -Uri "http://localhost:8080/api/ai/ask" -Method Post -Headers $headers -ContentType "application/json" -Body $aiBody

Write-Host "==================== ANSWER ===================="
Write-Host $aiResp.answer
Write-Host "==================== SOURCES ===================="
Write-Host ($aiResp.sources -join ", ")
Write-Host "==================== TOOLS INVOKED ===================="
Write-Host ($aiResp.toolsInvoked -join ", ")
