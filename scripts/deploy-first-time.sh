#!/usr/bin/env bash
# First production deploy into the KOVIL AWS account (docs/DEPLOY.md).
# Order: sts check -> bootstrap plan/apply (prompt) -> GitHub vars/envs -> prod plan -> STOP.
# Prod apply runs only with --apply, and only the plan file saved in this run.
#
# Usage: KOVIL_AWS_ACCOUNT_ID=<12-digit id> scripts/deploy-first-time.sh [--repo owner/name] [--apply]
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TF="$ROOT/infra/terraform"
REGION="ap-northeast-2"
export AWS_PROFILE="${AWS_PROFILE:-kovil}"
export AWS_DEFAULT_REGION="$REGION"
REPO=""
APPLY=0

die() { echo "ERROR: $*" >&2; exit 1; }
info() { echo "== $*"; }
confirm() {
  local answer
  read -r -p "$1 [y/N] " answer
  [[ "$answer" == "y" || "$answer" == "Y" ]]
}
out() { terraform -chdir="$TF/$1" output -raw "$2"; }

usage() {
  sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --apply) APPLY=1 ;;
    --repo) REPO="${2:?--repo needs owner/name}"; shift ;;
    -h|--help) usage; exit 0 ;;
    *) die "unknown argument: $1" ;;
  esac
  shift
done

for tool in aws terraform gh; do
  command -v "$tool" >/dev/null || die "$tool not on PATH"
done

info "1. AWS identity (profile $AWS_PROFILE)"
ACCOUNT="$(aws sts get-caller-identity --query Account --output text)" || die "aws login first (aws login --profile $AWS_PROFILE)"
[[ -n "${KOVIL_AWS_ACCOUNT_ID:-}" ]] || die "set KOVIL_AWS_ACCOUNT_ID to the KOVIL account id (guards against the shared DODA account)"
[[ "$ACCOUNT" == "$KOVIL_AWS_ACCOUNT_ID" ]] || die "profile resolves to $ACCOUNT, expected $KOVIL_AWS_ACCOUNT_ID"
REPO="${REPO:-$(gh repo view --json nameWithOwner --jq .nameWithOwner)}"
STATE_BUCKET="kovil-tfstate-$ACCOUNT"
echo "account=$ACCOUNT repo=$REPO state_bucket=$STATE_BUCKET region=$REGION"

info "2. Bootstrap (state bucket, OIDC roles, ECR). Local state: back it up after apply"
(
  cd "$TF/bootstrap"
  terraform init -input=false -no-color >/dev/null
  terraform plan -input=false -no-color -var "aws_account_id=$ACCOUNT" -var "github_repo=$REPO" -out=bootstrap.tfplan
  if confirm "Apply bootstrap in account $ACCOUNT?"; then
    terraform apply -input=false -no-color bootstrap.tfplan
  else
    die "bootstrap not applied"
  fi
)

info "3. GitHub repo variables and environments"
gh variable set AWS_ACCOUNT_ID --body "$ACCOUNT" --repo "$REPO"
gh variable set AWS_REGION --body "$REGION" --repo "$REPO"
gh variable set TFSTATE_BUCKET --body "$STATE_BUCKET" --repo "$REPO"
gh variable set AWS_PLAN_ROLE_ARN --body "$(out bootstrap plan_role_arn)" --repo "$REPO"
gh variable set AWS_APPLY_ROLE_ARN --body "$(out bootstrap apply_role_arn)" --repo "$REPO"
gh variable set AWS_BUILD_ROLE_ARN --body "$(out bootstrap build_role_arn)" --repo "$REPO"
gh variable set AWS_DEPLOY_ROLE_ARN_PROD --body "$(out bootstrap deploy_role_arn)" --repo "$REPO"
gh variable set ECR_REPOSITORY --body kovil-api --repo "$REPO"
gh variable set ECS_CLUSTER_PROD --body kovil-prod --repo "$REPO"
gh variable set ECS_SERVICE_PROD --body kovil-prod-api --repo "$REPO"
USER_ID="$(gh api user --jq .id)"
for env in infrastructure production; do
  # Owner is the only reviewer (solo founder, ADR-019); the environment gates every billable apply and prod deploy.
  printf '{"reviewers":[{"type":"User","id":%s}],"prevent_self_review":false,"deployment_branch_policy":{"protected_branches":true,"custom_branch_policies":false}}' "$USER_ID" \
    | gh api -X PUT "repos/$REPO/environments/$env" --input - >/dev/null
done
if [[ -n "${KOVIL_DOMAIN:-}" ]]; then
  echo "Domain mode: paste the Cloudflare API token when prompted"
  gh secret set CLOUDFLARE_API_TOKEN --repo "$REPO"
fi

info "4. Prod plan"
PROD="$TF/envs/prod"
LOCAL_VARS="$PROD/prod.local.tfvars"
if [[ ! -f "$LOCAL_VARS" ]]; then
  die "create $LOCAL_VARS (gitignored) with alert_emails, api_image (digest from build.yml), and domain_name/certificate_arn/cloudflare_zone_id only if using a domain; then re-run"
fi
terraform -chdir="$PROD" init -input=false -no-color -backend-config="bucket=$STATE_BUCKET" >/dev/null
terraform -chdir="$PROD" plan -input=false -no-color \
  -var-file=prod.tfvars -var-file=prod.local.tfvars -var "aws_account_id=$ACCOUNT" -out=prod.tfplan

info "5. Plan summary (owner review; nothing applied yet)"
terraform -chdir="$PROD" show -no-color prod.tfplan | grep -E '^Plan:|^  # ' | head -150 || true
if terraform -chdir="$PROD" show -no-color prod.tfplan | grep -q 'will be destroyed'; then
  echo "WARNING: plan destroys resources. Read them above before approving."
fi

if [[ "$APPLY" -ne 1 ]]; then
  echo
  echo "STOP. Review the plan above. To apply this exact plan: re-run with --apply"
  exit 0
fi

info "6. Apply prod plan (explicit --apply)"
if grep -Eq 'api_image.*0{64}' "$LOCAL_VARS" "$PROD/prod.tfvars" 2>/dev/null && ! grep -Eq 'api_image *= *"[^"]*@sha256:[0-9a-f]{64}"' "$LOCAL_VARS"; then
  die "api_image in prod.local.tfvars is still a placeholder; set the digest from the build workflow"
fi
terraform -chdir="$PROD" apply -input=false -no-color prod.tfplan
gh variable set API_URL_PROD --body "$(out envs/prod api_public_url)" --repo "$REPO"

echo
echo "Next (owner):"
echo "  a. Put a value in each kovil/prod/* secret (docs/DEPLOY.md, Secrets). Then set app_secrets_ready = true in prod.local.tfvars and re-run this script (plan + --apply)."
echo "  b. Confirm the SNS and budget email subscriptions."
echo "  c. Activate the Project cost allocation tag in Billing (docs/DEPLOY.md)."
echo "  d. Run the build workflow on main, then deploy-prod.yml with the digest."
