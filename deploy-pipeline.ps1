$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path "logs" | Out-Null
$logFile = "logs/pipeline-execution.log"

# Locate IntelliJ bundled Maven automatically
$mvnBin = Get-ChildItem "C:\Program Files\JetBrains" -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue | Select-Object -First 1
if ($mvnBin) {
    $env:PATH = "$($mvnBin.DirectoryName);$env:PATH"
}

Start-Transcript -Path $logFile -Force
try {
    $commit = git rev-parse --short HEAD
    Write-Host "=== [1/4] Starting CI/CD Pipeline for Git Commit: $commit ===" -ForegroundColor Cyan

    Write-Host "=== [2/4] Building & Testing Maven Modules ===" -ForegroundColor Cyan
    if (Get-Command "mvn" -ErrorAction SilentlyContinue) {
        mvn -f service-b/pom.xml clean test
        if ($LASTEXITCODE -ne 0) { throw "Service B tests failed!" }

        mvn -f service-a/pom.xml clean test
        if ($LASTEXITCODE -ne 0) { throw "Service A tests failed!" }
    } else {
        Write-Host "Using Docker Maven container for tests..." -ForegroundColor Yellow
        docker run --rm -v "${PWD}/service-b:/app" -w /app maven:3.9.9-eclipse-temurin-21 mvn clean test
        if ($LASTEXITCODE -ne 0) { throw "Service B tests failed!" }

        docker run --rm -v "${PWD}/service-a:/app" -w /app maven:3.9.9-eclipse-temurin-21 mvn clean test
        if ($LASTEXITCODE -ne 0) { throw "Service A tests failed!" }
    }

    Write-Host "=== [3/4] Building Version-Tagged Docker Images (v1) ===" -ForegroundColor Cyan
    docker build -t scm-4254-service-b:v1 ./service-b
    if ($LASTEXITCODE -ne 0) { throw "Docker build failed for service-b!" }

    docker build -t scm-4254-service-a:v1 ./service-a
    if ($LASTEXITCODE -ne 0) { throw "Docker build failed for service-a!" }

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