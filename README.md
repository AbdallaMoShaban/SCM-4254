# SCM-4254 — Distributed Microservices & CI/CD System

Multi-protocol distributed backend system for **Assignment 4254 (Task 7)**, combining **REST**, **gRPC**, **SOAP 1.1**, and **WebSocket** services with **JWT** authentication/authorization, **Kubernetes** deployment (`scm-4254`), and automated CI/CD via **Jenkins** and PowerShell scripts.

---

## Architecture Overview

* **Service A (`service-a`)**: Exposes REST endpoints, SOAP 1.1 availability endpoint, WebSocket updates, and JWT security enforcement; delegates capacity/booking operations to `service-b` over gRPC.
* **Service B (`service-b`)**: Handles gRPC capacity and reservation logic and maintains resource state.
* **Kubernetes (`k8s/`, namespace `scm-4254`)**: Runs `service-a` and `service-b` deployments, services, and secret/config manifests.
* **CI/CD & Automation**:
    * `Jenkinsfile`: Declarative pipeline for build, test, containerization/deployment stages.
    * `deploy-pipeline.ps1`: Local build, test, and deployment automation script.
    * `run-tests.ps1`: End-to-end verification suite covering JWT auth, role checks, REST CRUD, business rule boundaries, SOAP responses/faults, and gRPC failure handling.

---

## Security & Configuration

* Secrets such as `JWT_SECRET` are injected via environment variables or Kubernetes Secrets—never hardcoded in source files.
* Role-based access distinguishes `USER` and `ADMIN` privileges across protected endpoints.
* Initial seed resources and business rules are defined consistently across configuration (`assignment-config.json`) and service logic.

---

## Running Locally & On Kubernetes

### 1. Check Cluster & Pods
```powershell
kubectl cluster-info
kubectl get pods,svc -n scm-4254