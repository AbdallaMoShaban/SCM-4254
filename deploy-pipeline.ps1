$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path "logs" | Out-Null
$logFile = "logs/pipeline-execution.log"

Start-Transcript -Path $logFile -Force
try {
    $commit = git rev-parse --short HEAD
    Write-Host "=== [1/4] Starting CI/CD Pipeline for Git Commit: $commit ===" -ForegroundColor Cyan

    Write-Host "=== [2/4] Building & Testing Maven Modules ===" -ForegroundColor Cyan
    mvn -f service-b/pom.xml clean test
    if ($LASTEXITCODE -ne 0) { throw "Service B tests failed!" }

    mvn -f service-a/pom.xml clean test
    if ($LASTEXITCODE -ne 0) { throw "Service A tests failed!" }

    Write-Host "=== [3/4] Building Version-Tagged Docker Images (v1) ===" -ForegroundColor Cyan
    docker build -t scm-4254-service-b:v1 ./service-b
    if ($LASTEXITCODE -ne 0) { throw "Docker build failed for service-b!" }

    docker build -t scm-4254-service-a:v1 ./service-a
    if ($LASTEXITCODE -ne 0) { throw "Docker build failed for service-a!" }

    # If using kind cluster, uncomment the next two lines:
    # kind load docker-image scm-4254-service-b:v1
    # kind load docker-image scm-4254-service-a:v1

    Write-Host "=== [4/4] Deploying to Kubernetes Namespace: scm-4254 ===" -ForegroundColor Cyan
    kubectl apply -f k8s/namespace-secret.yaml
    kubectl apply -f k8s/services.yaml
    kubectl rollout status deployment/service-b -n scm-4254 --timeout=90s
    kubectl rollout status deployment/service-a -n scm-4254 --timeout=90s

    Write-Host "=== PIPELINE SUCCEEDED! ===" -ForegroundColor Green
    kubectl get pods,svc -n scm-4254
}
catch {
    Write-Error "PIPELINE FAILED: $_"
    exit 1
}
finally {
    Stop-Transcript
}