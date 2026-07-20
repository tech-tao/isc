#!/bin/bash
set -euo pipefail

# NOTE: This script is designed for a SINGLE first-run only.
# If interrupted mid-way, re-run individual gcloud commands manually
# (the 'create' commands will error if the resource already exists).
# To check which resources already exist before re-running:
#   gcloud projects list
#   gcloud artifacts repositories list --location=northamerica-northeast1
#   gcloud iam service-accounts list
#   gcloud iam workload-identity-pools list --location=global

# GCP Setup Script for ISC Project
# This script performs all one-time infrastructure setup on GCP for the isc-techtao project

PROJECT_ID="isc-techtao"
REGION="northamerica-northeast1"
ARTIFACT_REPO="isc"
SERVICE_ACCOUNT="isc-deployer@isc-techtao.iam.gserviceaccount.com"
WIF_POOL="github-pool"
WIF_PROVIDER="github-provider"
GITHUB_REPO="tech-tao/isc"
GITHUB_BRANCH="refs/heads/main"

echo "Starting GCP infrastructure setup for ISC project..."
echo ""

# Step 1: Create GCP project and set as active
echo "=== Step 1: Create GCP project and set as active ==="
gcloud projects create "$PROJECT_ID" --name="ISC TechTao"
gcloud config set project "$PROJECT_ID"
echo ""

# Step 2: Link billing account
echo "=== Step 2: Link billing account ==="
echo "Please run the following command to list your billing accounts:"
echo "  gcloud billing accounts list"
echo ""
read -p "Enter your billing account ID (format: XXXXXX-XXXXXX-XXXXXX): " BILLING_ACCOUNT_ID
echo "Linking billing account to project..."
gcloud billing projects link "$PROJECT_ID" --billing-account="$BILLING_ACCOUNT_ID"
echo ""

# Step 3: Enable required APIs
echo "=== Step 3: Enable required APIs ==="
gcloud services enable \
  run.googleapis.com \
  artifactregistry.googleapis.com \
  iamcredentials.googleapis.com \
  sts.googleapis.com \
  cloudresourcemanager.googleapis.com
echo ""

# Step 4: Create Artifact Registry Docker repository
echo "=== Step 4: Create Artifact Registry Docker repository ==="
gcloud artifacts repositories create "$ARTIFACT_REPO" \
  --repository-format=docker \
  --location="$REGION" \
  --description="ISC API Docker images"
echo ""

# Step 5: Create Service Account
echo "=== Step 5: Create Service Account ==="
gcloud iam service-accounts create isc-deployer \
  --display-name="ISC GitHub Actions Deployer"
echo ""

# Step 6: Grant minimum required IAM roles
echo "=== Step 6: Grant minimum required IAM roles ==="
SA="$SERVICE_ACCOUNT"

gcloud projects add-iam-policy-binding "$PROJECT_ID" \
  --member="serviceAccount:$SA" \
  --role="roles/artifactregistry.writer"

gcloud projects add-iam-policy-binding "$PROJECT_ID" \
  --member="serviceAccount:$SA" \
  --role="roles/run.developer"

gcloud projects add-iam-policy-binding "$PROJECT_ID" \
  --member="serviceAccount:$SA" \
  --role="roles/iam.serviceAccountUser"
echo ""

# Step 7: Create Workload Identity Pool
echo "=== Step 7: Create Workload Identity Pool ==="
gcloud iam workload-identity-pools create "$WIF_POOL" \
  --location=global \
  --display-name="GitHub Actions Pool"
echo ""

# Step 8: Create OIDC Provider bound to the GitHub repo
echo "=== Step 8: Create OIDC Provider bound to the GitHub repo ==="
gcloud iam workload-identity-pools providers create-oidc "$WIF_PROVIDER" \
  --location=global \
  --workload-identity-pool="$WIF_POOL" \
  --display-name="GitHub Provider" \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository,attribute.ref=assertion.ref" \
  --attribute-condition="assertion.repository=='$GITHUB_REPO' && assertion.ref=='$GITHUB_BRANCH'"
echo ""

# Step 9: Allow the Provider to impersonate the Service Account
echo "=== Step 9: Allow the Provider to impersonate the Service Account ==="
PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')
SA="$SERVICE_ACCOUNT"

gcloud iam service-accounts add-iam-policy-binding "$SA" \
  --role="roles/iam.workloadIdentityUser" \
  --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/$WIF_POOL/attribute.repository/$GITHUB_REPO"
echo ""

# Step 10: Print GitHub Secrets values
echo "=== Step 10: GitHub Secrets Configuration ==="
WIF_PROVIDER_VALUE="projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/$WIF_POOL/providers/$WIF_PROVIDER"

echo ""
echo "########################################"
echo "  ADD THESE SECRETS TO GITHUB"
echo "########################################"
echo ""
echo "Go to: https://github.com/tech-tao/isc/settings/secrets/actions"
echo ""
echo "Create these three repository secrets:"
echo ""
echo "  GCP_PROJECT_ID:"
echo "    $PROJECT_ID"
echo ""
echo "  WIF_PROVIDER:"
echo "    $WIF_PROVIDER_VALUE"
echo ""
echo "  WIF_SERVICE_ACCOUNT:"
echo "    $SERVICE_ACCOUNT"
echo ""
echo "########################################"
echo ""

echo "GCP infrastructure setup complete!"
