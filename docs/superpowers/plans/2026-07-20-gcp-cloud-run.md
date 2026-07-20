# GCP Cloud Run Deployment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deploy `isc-api` to GCP Cloud Run in `northamerica-northeast1` with a public HTTPS URL, auto-deployed on every push to `main` via GitHub Actions + Workload Identity Federation.

**Architecture:** Multi-stage Dockerfile (Maven builder + JRE Alpine runner) produces a ~200MB image pushed to Artifact Registry. GitHub Actions authenticates to GCP via Workload Identity Federation (no stored JSON keys), builds the image, and deploys to Cloud Run on each push to `main`.

**Tech Stack:** Docker, GCP Cloud Run, GCP Artifact Registry, GCP IAM Workload Identity Federation, GitHub Actions, Spring Boot 3.3.0 fat jar, Java 21, Maven 3.9

## Global Constraints

- GCP region: `northamerica-northeast1` (Canadian data residency — mandatory)
- GCP project ID: `isc-techtao`
- Service Account: `isc-deployer@isc-techtao.iam.gserviceaccount.com`
- Artifact Registry repo: `isc` (Docker format)
- Cloud Run service name: `isc-api`
- Cloud Run: memory=1Gi, cpu=1, max-instances=3, allow-unauthenticated, port=8080
- GitHub repo: `tech-tao/isc`, WIF bound to `main` branch only
- No JSON keys stored anywhere — Workload Identity Federation only

---

### Task 1: Dockerfile and .dockerignore

**Files:**
- Create: `Dockerfile` (project root)
- Create: `.dockerignore` (project root)

**Interfaces:**
- Produces: Docker image `isc-api:local` that starts on port 8080 and responds to `GET /v3/api-docs`

- [ ] **Step 1: Create `.dockerignore`**

Create `/Users/rantao/workspace/isc/.dockerignore`:

```
target/
.git/
.github/
docs/
documents/
*.md
*.iml
.idea/
*.log
```

- [ ] **Step 2: Create `Dockerfile`**

Create `/Users/rantao/workspace/isc/Dockerfile`:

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

- [ ] **Step 3: Build the image locally**

```bash
cd /Users/rantao/workspace/isc
docker build -t isc-api:local .
```

Expected: build completes successfully, final image visible in `docker images | grep isc-api`. First build takes ~3-5 minutes (dependency download). Rebuild with unchanged poms takes <60s.

- [ ] **Step 4: Run and verify the container starts**

```bash
docker run --rm -d -p 8080:8080 --name isc-test isc-api:local
sleep 10
curl -s http://localhost:8080/v3/api-docs | python3 -m json.tool | head -10
docker stop isc-test
```

Expected: JSON output beginning with `"openapi": "3.0.1"` (or similar). If the curl fails, check logs with `docker logs isc-test`.

- [ ] **Step 5: Commit**

```bash
git add Dockerfile .dockerignore
git commit -m "feat: add multi-stage Dockerfile and .dockerignore for Cloud Run"
```

---

### Task 2: GCP Infrastructure Setup (One-Time Manual Steps)

**Files:** None — all gcloud CLI commands. Run from any terminal with `gcloud` installed and authenticated (`gcloud auth login`).

**Interfaces:**
- Produces:
  - GCP project `isc-techtao` with billing enabled
  - Artifact Registry repo `northamerica-northeast1-docker.pkg.dev/isc-techtao/isc`
  - Service Account `isc-deployer@isc-techtao.iam.gserviceaccount.com`
  - Workload Identity Pool `github-pool` + Provider `github-provider`
  - Three values for GitHub Secrets: `GCP_PROJECT_ID`, `WIF_PROVIDER`, `WIF_SERVICE_ACCOUNT`

- [ ] **Step 1: Create GCP project and set as active**

```bash
gcloud projects create isc-techtao --name="ISC TechTao"
gcloud config set project isc-techtao
```

Expected: `Created [https://cloudresourcemanager.googleapis.com/v1/projects/isc-techtao]`

- [ ] **Step 2: Link billing account**

```bash
gcloud billing accounts list
```

Copy your billing account ID (format: `XXXXXX-XXXXXX-XXXXXX`), then:

```bash
gcloud billing projects link isc-techtao --billing-account=<BILLING_ACCOUNT_ID>
```

Expected: `billingAccountName: billingAccounts/...` in the output. Without billing, Cloud Run and Artifact Registry cannot be enabled.

- [ ] **Step 3: Enable required APIs**

```bash
gcloud services enable \
  run.googleapis.com \
  artifactregistry.googleapis.com \
  iamcredentials.googleapis.com \
  cloudresourcemanager.googleapis.com
```

Expected: `Operation "operations/..." finished successfully.` This takes ~1 minute.

- [ ] **Step 4: Create Artifact Registry Docker repository**

```bash
gcloud artifacts repositories create isc \
  --repository-format=docker \
  --location=northamerica-northeast1 \
  --description="ISC API Docker images"
```

Expected: `Created repository [isc]`

- [ ] **Step 5: Create Service Account**

```bash
gcloud iam service-accounts create isc-deployer \
  --display-name="ISC GitHub Actions Deployer"
```

Expected: `Created service account [isc-deployer]`

- [ ] **Step 6: Grant minimum required IAM roles**

```bash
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
```

Expected: each command prints an updated IAM policy JSON. No errors.

- [ ] **Step 7: Create Workload Identity Pool**

```bash
gcloud iam workload-identity-pools create github-pool \
  --location=global \
  --display-name="GitHub Actions Pool"
```

Expected: `Created workload identity pool [github-pool]`

- [ ] **Step 8: Create OIDC Provider bound to the GitHub repo**

```bash
gcloud iam workload-identity-pools providers create-oidc github-provider \
  --location=global \
  --workload-identity-pool=github-pool \
  --display-name="GitHub Provider" \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository,attribute.ref=assertion.ref" \
  --attribute-condition="assertion.repository=='tech-tao/isc' && assertion.ref=='refs/heads/main'"
```

Expected: `Created workload identity pool provider [github-provider]`

- [ ] **Step 9: Allow the Provider to impersonate the Service Account**

```bash
PROJECT_NUMBER=$(gcloud projects describe isc-techtao --format='value(projectNumber)')
SA="isc-deployer@isc-techtao.iam.gserviceaccount.com"

gcloud iam service-accounts add-iam-policy-binding $SA \
  --role="roles/iam.workloadIdentityUser" \
  --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github-pool/attribute.repository/tech-tao/isc"
```

Expected: updated policy JSON with the new binding.

- [ ] **Step 10: Print GitHub Secrets values**

```bash
PROJECT_NUMBER=$(gcloud projects describe isc-techtao --format='value(projectNumber)')
echo "=== Add these to GitHub Secrets ==="
echo "GCP_PROJECT_ID: isc-techtao"
echo "WIF_PROVIDER: projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github-pool/providers/github-provider"
echo "WIF_SERVICE_ACCOUNT: isc-deployer@isc-techtao.iam.gserviceaccount.com"
```

Copy these three values — you'll need them in Task 3.

- [ ] **Step 11: Add GitHub Secrets**

Go to `https://github.com/tech-tao/isc/settings/secrets/actions` and create three repository secrets:

| Name | Value |
|------|-------|
| `GCP_PROJECT_ID` | `isc-techtao` |
| `WIF_PROVIDER` | value from Step 10 |
| `WIF_SERVICE_ACCOUNT` | `isc-deployer@isc-techtao.iam.gserviceaccount.com` |

No commit needed for this task — all changes are in GCP and GitHub UI.

---

### Task 3: GitHub Actions Workflow

**Files:**
- Create: `.github/workflows/deploy.yml`

**Interfaces:**
- Consumes: GitHub Secrets `GCP_PROJECT_ID`, `WIF_PROVIDER`, `WIF_SERVICE_ACCOUNT` (set in Task 2)
- Consumes: Docker image built from Dockerfile (Task 1)
- Produces: Live Cloud Run service URL printed in the workflow summary

- [ ] **Step 1: Create the workflow directory**

```bash
mkdir -p /Users/rantao/workspace/isc/.github/workflows
```

- [ ] **Step 2: Create `.github/workflows/deploy.yml`**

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
      id-token: write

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
        id: deploy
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

      - name: Show deployed URL
        run: echo "Deployed to ${{ steps.deploy.outputs.url }}"
```

- [ ] **Step 3: Commit and push to main**

```bash
git add .github/workflows/deploy.yml
git commit -m "feat: add GitHub Actions workflow for Cloud Run deployment"
git push origin main
```

Note: push to `main` triggers the workflow immediately. If your default branch is `master`, either rename it to `main` or change `branches: [main]` to `branches: [master]` in the workflow.

- [ ] **Step 4: Monitor the workflow**

Go to `https://github.com/tech-tao/isc/actions`. The workflow `Build and Deploy to Cloud Run` should appear and start running. Total expected duration: 5-10 minutes (first run downloads Maven deps).

Expected: all steps green. The final "Show deployed URL" step prints the Cloud Run URL, e.g.:
`Deployed to https://isc-api-<hash>-nn.a.run.app`

- [ ] **Step 5: Verify the live endpoint**

```bash
# Replace with your actual Cloud Run URL from the workflow output
curl -s https://isc-api-<hash>-nn.a.run.app/v3/api-docs | python3 -m json.tool | head -10
```

Expected: JSON starting with `"openapi": "3.0.1"`. Also verify Swagger UI at `https://isc-api-<hash>-nn.a.run.app/swagger-ui.html` in a browser.

- [ ] **Step 6: Update STATUS.md with the live URL**

Open `docs/STATUS.md` and add the Cloud Run URL to the Infrastructure section:

```markdown
- [x] GCP Cloud Run deployment (`northamerica-northeast1`)
- [x] Dockerfile + GitHub Actions CI/CD  
- [x] Public demo URL: https://isc-api-<hash>-nn.a.run.app
```

```bash
git add docs/STATUS.md
git commit -m "docs: record Cloud Run demo URL in STATUS.md"
git push origin main
```
