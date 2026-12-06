param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$AdminEmail = "admin@orderpulse.demo",
    [string]$AdminPassword = "Admin@123"
)

$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession

Write-Host "1) Signing in as $AdminEmail..." -ForegroundColor Cyan
$loginBody = @{ email = $AdminEmail; password = $AdminPassword } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/login" -Body $loginBody -ContentType "application/json" -WebSession $session
$headers = @{ "X-CSRF-Token" = $loginResp.csrfToken }

function Invoke-DemoCall($Title, $Method, $Url, $UseCsrf = $false) {
    Write-Host "`n$Title" -ForegroundColor Yellow
    try {
        $reqHeaders = if ($UseCsrf) { $headers } else { @{} }
        $resp = Invoke-WebRequest -Method $Method -Uri $Url -Headers $reqHeaders -WebSession $session
        Write-Host "HTTP $($resp.StatusCode): $($resp.Content)"
    } catch {
        $errResp = $_.Exception.Response
        if ($errResp) {
            $reader = New-Object System.IO.StreamReader($errResp.GetResponseStream())
            Write-Host "HTTP $([int]$errResp.StatusCode): $($reader.ReadToEnd())"
        } else {
            Write-Host $_.Exception.Message -ForegroundColor Red
        }
    }
}

Invoke-DemoCall "2) Scenario 1 - Order Success (201)" "Post" "$BaseUrl/api/demo/order-success" $true
Invoke-DemoCall "3) Scenario 2 - Validation Error (400)" "Post" "$BaseUrl/api/demo/order-validation-error" $true
Invoke-DemoCall "4) Scenario 3 - Invalid Order ID (404)" "Get" "$BaseUrl/api/demo/invalid-order"
Invoke-DemoCall "5) Scenario 4 - Simulated Exception (500)" "Get" "$BaseUrl/api/demo/exception"
Invoke-DemoCall "6) Scenario 5 - Slow Request (2.5s)" "Get" "$BaseUrl/api/demo/slow?delayMs=2500"
Invoke-DemoCall "7) Scenario 6 - DB Failure (503)" "Get" "$BaseUrl/api/demo/db-failure"
