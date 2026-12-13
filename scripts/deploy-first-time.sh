#!/usr/bin/env bash
# One-time bootstrap of the KOVIL company AWS account (docs/runbooks/deploy-kovil-account.md).
# Order: sts check -> bootstrap plan/apply (prompt) -> GitHub vars/environments -> STOP.
# The account is frozen (kovil-cost-hard-stop on user eric): run this only inside the owner's go-live window, after the
# itemised cost approval and detaching the freeze; the runbook then applies kovil-prod locally and re-attaches it.
#
# Usage: aws login --profile kovil; scripts/deploy-first-time.sh [--repo owner/name]
#        KOVIL_AWS_ACCOUNT_ID defaults to the KOVIL account 088146583376.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TF="$ROOT/infra/terraform"
REGION="ap-northeast-2"
export AWS_PROFILE="${AWS_PROFILE:-kovil}"
export AWS_DEFAULT_REGION="$REGION"
REPO=""
KOVIL_AWS_ACCOUNT_ID="${KOVIL_AWS_ACCOUNT_ID:-088146583376}"
DODA_AWS_ACCOUNT_ID="007303174696" # deleted DODA-era account: never a target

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
[[ "$KOVIL_AWS_ACCOUNT_ID" != "$DODA_AWS_ACCOUNT_ID" ]] || die "$DODA_AWS_ACCOUNT_ID is DODA's account; KOVIL deploys only to KOVIL's account"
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
gh variable set AWS_DEPLOY_ROLE_ARN --body "$(out bootstrap deploy_role_arn)" --repo "$REPO"
gh variable set ECR_REPOSITORY --body kovil-api --repo "$REPO"
gh variable set ECS_CLUSTER_KOVIL --body kovil-prod --repo "$REPO"
USER_ID="$(gh api user --jq .id)"
for env in infrastructure production; do
  # Owner is the only reviewer (solo founder, ADR-019); the environment gates every billable apply and prod deploy.
  printf '{"reviewers":[{"type":"User","id":%s}],"prevent_self_review":false,"deployment_branch_policy":{"protected_branches":true,"custom_branch_policies":false}}' "$USER_ID" \
    | gh api -X PUT "repos/$REPO/environments/$env" --input - >/dev/null
done
if [[ -n "${KOVIL_DOMAIN:-}" ]]; then
  gh variable set KOVIL_API_BASE_URL --body "https://api.$KOVIL_DOMAIN" --repo "$REPO"
fi
echo "Paste the KOVIL Cloudflare API token (Account: Cloudflare Tunnel Edit, Zone: DNS Edit) when prompted"
gh secret set CLOUDFLARE_API_TOKEN --repo "$REPO"
echo "Paste kovil-prod.local.tfvars (domain_name, cloudflare_account_id, cloudflare_zone_id, alert_emails), then Ctrl-D"
gh secret set KOVIL_PROD_LOCAL_TFVARS --repo "$REPO"

echo
echo "STOP. Bootstrap done. Back up infra/terraform/bootstrap/terraform.tfstate (local state)."
echo "Next, still in the go-live window (docs/runbooks/deploy-kovil-account.md):"
echo "  a. Add the deploy role to the kovil-hard-stop budget action; Actions > build on main, note the digest."
echo "  b. Apply envs/kovil-prod locally as eric (the GitHub apply role carries the freeze), fill kovil/prod/app,"
echo "     set app_secrets_ready = true, apply again."
echo "  c. Re-attach kovil-cost-hard-stop to eric immediately."
echo "  d. Set repo var KOVIL_DEPLOY_ENABLED=true; Actions > deploy-kovil-account with the digest; approve on 'production'."

