#!/usr/bin/env bash
# Registers one KOVIL CI runner on the local instance. Run by SSM Run Command (see README in PR body).
# Usage: register-runners.sh <registration-token>   (token minted via gh api, expires in 1h, never stored)
set -euo pipefail
TOKEN="$1"
[ -f /var/lib/kovil/bootstrap.done ] || { echo "bootstrap not finished" >&2; exit 1; }
cd /opt/actions-runner
NAME="kovil-$(hostname)"
sudo -u gharunner ./config.sh --unattended --url https://github.com/EricWijesinghe/Kovil \
  --token "$TOKEN" --name "$NAME" --labels kovil --work _work
printf 'ACTIONS_RUNNER_HOOK_JOB_COMPLETED=/opt/kovil-runner/job-completed.sh\n' >> .env
./svc.sh install gharunner
./svc.sh start
