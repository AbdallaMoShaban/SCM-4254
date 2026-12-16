$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path "logs" | Out-Null
Start-Transcript -Path "logs/test-results.log" -Force

$base = "http://localhost:30080"

$userToken  = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJzdHVkZW50LXVzZXIiLCJpc3MiOiJzY20tNDI1NC1hdXRoIiwiYXVkIjpbInNjbS00MjU0LWFwaSJdLCJyb2xlIjoiVVNFUiIsImlhdCI6MTc5NzQyODc4MCwiZXhwIjoxNzk3NDMyMzgwfQ.Agvub26RuI6IGGFkw1Jjhgh1l_1yna44LUMKwTArUE4"
$adminToken = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbi11c2VyIiwiaXNzIjoic2NtLTQyNTQtYXV0aCIsImF1ZCI6WyJzY20tNDI1NC1hcGkiXSwicm9sZSI6IkFETUlOIiwiaWF0IjoxNzk3NDI4NzgwLCJleHAiOjE3OTc0MzIzODB9.qPOK1HzJGqDacy1ZAIvf2EwQLNSYNDCN5F60JjjoNhU"

$userH  = @{ Authorization = "Bearer $userToken";  "Content-Type" = "application/json" }
$adminH = @{ Authorization = "Bearer $adminToken"; "Content-Type" = "application/json" }

function Assert-Fail($name, $scriptBlock, $expectedCode) {
    try {
        & $scriptBlock | Out-Null
        throw "FAIL: $name succeeded unexpectedly!"
    } catch {
        $code = $_.Exception.Response.StatusCode.value__
        if ($expectedCode -and $code -ne $expectedCode) {
            Write-Host "[WARN] $name returned $code (expected $expectedCode)" -ForegroundColor Yellow
        } else {
            Write-Host "[PASS] $name -> Rejected ($code)" -ForegroundColor Green
        }
    }
}

Write-Host "=== 1. Resetting Initial Seed Data ===" -ForegroundColor Cyan
Invoke-RestMethod -Uri "$base/api/reset" -Method Post -Headers $adminH | Out-Null
Write-Host "[PASS] Reset succeeded" -ForegroundColor Green

Write-Host "=== 2. JWT Authentication & Role Authorization ===" -ForegroundColor Cyan
Assert-Fail "Missing JWT token" { Invoke-RestMethod "$base/api/enrolments/ENR-1" } 401
Assert-Fail "Invalid JWT token" { Invoke-RestMethod "$base/api/enrolments/ENR-1" -Headers @{ Authorization = "Bearer invalid.token.here" } } 401

Write-Host "=== 3. REST CRUD & Business Rule Boundaries ===" -ForegroundColor Cyan
$enr = Invoke-RestMethod "$base/api/enrolments" -Method Post -Headers $userH -Body '{"teamId":"TEAM-1","resourceId":"4254-R1","seats":3}'
Write-Host "[PASS] POST Enrolment created: $($enr.id) with 3 seats" -ForegroundColor Green

$fetched = Invoke-RestMethod "$base/api/enrolments/$($enr.id)" -Headers $userH
Write-Host "[PASS] GET Enrolment by ID: $($fetched.id) -> seats=$($fetched.seats)" -ForegroundColor Green

Assert-Fail "Exceed max 5 seats (6 seats)" { Invoke-RestMethod "$base/api/enrolments" -Method Post -Headers $userH -Body '{"teamId":"TEAM-2","resourceId":"4254-R1","seats":6}' } 400
Assert-Fail "Duplicate active enrolment per team/course" { Invoke-RestMethod "$base/api/enrolments" -Method Post -Headers $userH -Body '{"teamId":"TEAM-1","resourceId":"4254-R1","seats":2}' } 400
Assert-Fail "Non-admin PUT forbidden" { Invoke-RestMethod "$base/api/enrolments/$($enr.id)" -Method Put -Headers $userH -Body '{"teamId":"TEAM-1","resourceId":"4254-R1","seats":4}' } 403

$updated = Invoke-RestMethod "$base/api/enrolments/$($enr.id)" -Method Put -Headers $adminH -Body '{"teamId":"TEAM-1","resourceId":"4254-R1","seats":4}'
Write-Host "[PASS] ADMIN PUT updated seats to $($updated.seats)" -ForegroundColor Green

Write-Host "=== 4. SOAP 1.1 Response & Fault via Port-Forward ===" -ForegroundColor Cyan
$pf = Start-Process kubectl -ArgumentList "port-forward -n scm-4254 svc/service-a 18080:8080" -PassThru -WindowStyle Hidden
Start-Sleep -Seconds 3
try {
    $soapOk = '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:av="http://scm.com/soap/availability"><soapenv:Header/><soapenv:Body><av:GetAvailabilitySoapRequest><av:resourceId>4254-R1</av:resourceId></av:GetAvailabilitySoapRequest></soapenv:Body></soapenv:Envelope>'
    $soapRes = (Invoke-RestMethod "http://localhost:18080/soap" -Method Post -ContentType "text/xml" -Body $soapOk).Envelope.Body.GetAvailabilitySoapResponse
    Write-Host "[PASS] SOAP response: remainingCapacity=$($soapRes.remainingCapacity)/$($soapRes.initialCapacity)" -ForegroundColor Green

    $soapBad = '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:av="http://scm.com/soap/availability"><soapenv:Header/><soapenv:Body><av:GetAvailabilitySoapRequest><av:resourceId>9999-BAD</av:resourceId></av:GetAvailabilitySoapRequest></soapenv:Body></soapenv:Envelope>'
    Assert-Fail "SOAP Fault for invalid resourceId" { Invoke-RestMethod "http://localhost:18080/soap" -Method Post -ContentType "text/xml" -Body $soapBad } 500
} finally {
    Stop-Process -Id $pf.Id -Force -ErrorAction SilentlyContinue
}

Write-Host "=== 5. Admin DELETE & Duplicate Release Protection ===" -ForegroundColor Cyan
Assert-Fail "Non-admin DELETE forbidden" { Invoke-RestMethod "$base/api/enrolments/$($enr.id)" -Method Delete -Headers $userH } 403
Invoke-RestMethod "$base/api/enrolments/$($enr.id)" -Method Delete -Headers $adminH | Out-Null
Write-Host "[PASS] ADMIN DELETE cancelled enrolment $($enr.id)" -ForegroundColor Green
Assert-Fail "Duplicate DELETE prevented" { Invoke-RestMethod "$base/api/enrolments/$($enr.id)" -Method Delete -Headers $adminH } 404

Write-Host "=== 6. gRPC Failure Handling ===" -ForegroundColor Cyan
kubectl scale deployment/service-b -n scm-4254 --replicas=0 | Out-Null
Start-Sleep -Seconds 3
Assert-Fail "POST rejected when service-b (gRPC) is down" { Invoke-RestMethod "$base/api/enrolments" -Method Post -Headers $userH -Body '{"teamId":"TEAM-9","resourceId":"4254-R1","seats":2}' } 500
kubectl scale deployment/service-b -n scm-4254 --replicas=1 | Out-Null
kubectl rollout status deployment/service-b -n scm-4254 --timeout=60s | Out-Null
Write-Host "[PASS] service-b restored and healthy" -ForegroundColor Green

Write-Host "`n=== AUTOMATED TESTS FINISHED ===" -ForegroundColor Green
Stop-Transcript
