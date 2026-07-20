# GCP Cloud Run Deployment — Design Spec

**Date:** 2026-07-20  
**Author:** Ran Tao (Tech-Tao Solutions Inc.)  
**Status:** Approved

---

## Goal

Deploy `isc-api` to GCP Cloud Run in `northamerica-northeast1` (Canadian data residency) with a public demo URL, automated via GitHub Actions on every push to `main`.

---

## Architecture Overview

```
GitHub push (main)
    │
    ▼
GitHub Actions workflow
    ├─ 1. Workload Identity Federation → short-lived GCP token
    ├─ 2. mvn package -DskipTests (fat jar, with ~/.m2 cache)
    ├─ 3. docker build (multi-stage Dockerfile)
    ├─ 4. docker push → Artifact Registry
    │       northamerica-northeast1-docker.pkg.dev/<PROJECT_ID>/isc/isc-api
    └─ 5. gcloud run deploy → Cloud Run service
               region: northamerica-northeast1
               port: 8080, memory: 1Gi, cpu: 1
               max-instances: 3
               allow-unauthenticated (public demo)
```

**GCP Resources:**
| Resource | Name |
|----------|------|
| GCP Project | `isc-techtao` |
| Artifact Registry repo | `isc` (Docker, `northamerica-northeast1`) |
| Cloud Run service | `isc-api` |
| Service Account | `isc-deployer@isc-techtao.iam.gserviceaccount.com` |
| Workload Identity Pool | `github-pool` |
| Workload Identity Provider | `github-provider` |

---

## Dockerfile

Location: `/Dockerfile` (project root)

```dockerfile
# ── Stage 1: build ──────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY isc-common/pom.xml isc-common/
COPY isc-pdf/pom.xml    isc-pdf/
COPY isc-rules/pom.xml  isc-rules/
COPY isc-report/pom.xml isc-report/
COPY isc-api/pom.xml    isc-api/
RUN mvn dependency:go-offline -q
COPY . .
RUN mvn package -pl isc-api -am -DskipTests -q

# ── Stage 2: run ─────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /workspace/isc-api/target/isc-api-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Design decisions:**
- `dependency:go-offline` in its own layer: Docker cache skips dependency download when poms unchanged
- `-pl isc-api -am`: builds only isc-api and its transitive module dependencies
- `jre-alpine` runner: ~100MB smaller than JDK image; estimated final image size ~200MB

---

## GitHub Actions Workflow

Location: `.github/workflows/deploy.yml`  
Trigger: push to `main`

```yaml
name: Build and Deploy to Cloud Run

on:
  push:
    branches: [main]

env:
  PROJECT_ID: ${{ secrets.GCP_PROJECT_ID }}
  REGION: northamerica-northeast1
  REPO: isc
  IMAGE: isc-api

jobs:
  deploy:
    runs-on: ubuntu-latest
    permissions:
      contents: read
      id-token: write   # required for Workload Identity Federation

    steps:
      - uses: actions/checkout@v4

      - name: Authenticate to GCP
        uses: google-github-actions/auth@v2
        with:
          workload_identity_provider: ${{ secrets.WIF_PROVIDER }}
          service_account: ${{ secrets.WIF_SERVICE_ACCOUNT }}

      - name: Configure Docker for Artifact Registry
        run: gcloud auth configure-docker ${{ env.REGION }}-docker.pkg.dev --quiet

      - name: Cache Maven dependencies
        uses: actions/cache@v4
        with:
          path: ~/.m2
          key: ${{ runner.os }}-m2-${{ hashFiles('**/pom.xml') }}
          restore-keys: ${{ runner.os }}-m2-

      - name: Set up Java 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'

      - name: Build fat jar
        run: mvn package -pl isc-api -am -DskipTests -q

      - name: Build and push Docker image
        run: |
          IMAGE_URI=${{ env.REGION }}-docker.pkg.dev/${{ env.PROJECT_ID }}/${{ env.REPO }}/${{ env.IMAGE }}
          docker build -t $IMAGE_URI:${{ github.sha }} -t $IMAGE_URI:latest .
          docker push $IMAGE_URI:${{ github.sha }}
          docker push $IMAGE_URI:latest

      - name: Deploy to Cloud Run
        uses: google-github-actions/deploy-cloudrun@v2
        with:
          service: isc-api
          region: ${{ env.REGION }}
          image: ${{ env.REGION }}-docker.pkg.dev/${{ env.PROJECT_ID }}/${{ env.REPO }}/${{ env.IMAGE }}:${{ github.sha }}
          flags: >
            --memory=1Gi
            --cpu=1
            --max-instances=3
            --allow-unauthenticated
            --port=8080
```

---

## GitHub Secrets Required

| Secret | Value |
|--------|-------|
| `GCP_PROJECT_ID` | `isc-techtao` |
| `WIF_PROVIDER` | `projects/<NUMBER>/locations/global/workloadIdentityPools/github-pool/providers/github-provider` |
| `WIF_SERVICE_ACCOUNT` | `isc-deployer@isc-techtao.iam.gserviceaccount.com` |

---

## GCP One-Time Setup Commands

Run these locally with `gcloud` CLI before the first deploy. Replace `<BILLING_ACCOUNT_ID>` with your billing account.

```bash
# 1. Create project
gcloud projects create isc-techtao --name="ISC TechTao"
gcloud config set project isc-techtao

# 2. Link billing (get account ID first)
gcloud billing accounts list
gcloud billing projects link isc-techtao --billing-account=<BILLING_ACCOUNT_ID>

# 3. Enable required APIs
gcloud services enable \
  run.googleapis.com \
  artifactregistry.googleapis.com \
  iamcredentials.googleapis.com \
  cloudresourcemanager.googleapis.com

# 4. Create Artifact Registry repository
gcloud artifacts repositories create isc \
  --repository-format=docker \
  --location=northamerica-northeast1 \
  --description="ISC API Docker images"

# 5. Create Service Account
gcloud iam service-accounts create isc-deployer \
  --display-name="ISC GitHub Actions Deployer"

# 6. Grant minimum required permissions
PROJECT_NUMBER=$(gcloud projects describe isc-techtao --format='value(projectNumber)')
SA="isc-deployer@isc-techtao.iam.gserviceaccount.com"

gcloud projects add-iam-policy-binding isc-techtao \
  --member="serviceAccount:$SA" \
  --role="roles/artifactregistry.writer"

gcloud projects add-iam-policy-binding isc-techtao \
  --member="serviceAccount:$SA" \
  --role="roles/run.developer"

gcloud projects add-iam-policy-binding isc-techtao \
  --member="serviceAccount:$SA" \
  --role="roles/iam.serviceAccountUser"

# 7. Create Workload Identity Pool
gcloud iam workload-identity-pools create github-pool \
  --location=global \
  --display-name="GitHub Actions Pool"

# 8. Create OIDC Provider (bound to tech-tao/isc repo, main branch only)
gcloud iam workload-identity-pools providers create-oidc github-provider \
  --location=global \
  --workload-identity-pool=github-pool \
  --display-name="GitHub Provider" \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository,attribute.ref=assertion.ref" \
  --attribute-condition="assertion.repository=='tech-tao/isc' && assertion.ref=='refs/heads/main'"

# 9. Allow the WIF provider to impersonate the service account
gcloud iam service-accounts add-iam-policy-binding $SA \
  --role="roles/iam.workloadIdentityUser" \
  --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github-pool/attribute.repository/tech-tao/isc"

# 10. Get values to put in GitHub Secrets
echo "WIF_PROVIDER: projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github-pool/providers/github-provider"
echo "WIF_SERVICE_ACCOUNT: $SA"
echo "GCP_PROJECT_ID: isc-techtao"
```

---

## Files to Create

| File | Description |
|------|-------------|
| `Dockerfile` | Multi-stage build (project root) |
| `.github/workflows/deploy.yml` | GitHub Actions CI/CD workflow |
| `.dockerignore` | Exclude `target/`, `*.md`, `.git` from build context |

---

## Cloud Run Service Limits

| Parameter | Value | Reason |
|-----------|-------|--------|
| Memory | 1Gi | iText 7 + PDFBox PDF processing |
| CPU | 1 | Sufficient for demo load |
| Max instances | 3 | Cost cap for demo period |
| Timeout | 300s (default) | PDF processing can take a few seconds |
| Port | 8080 | Matches Spring Boot default |
