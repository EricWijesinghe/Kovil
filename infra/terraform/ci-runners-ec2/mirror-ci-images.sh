#!/usr/bin/env bash
# Copies the CI images from Docker Hub into the kovil-ci-mirror ECR repos (no Docker daemon needed).
# Run from this directory after `terraform apply` (repos exist) with AWS_PROFILE=kovil and crane on PATH.
# Re-run whenever an entry of var.ci_mirror_images or the digest in backend/Dockerfile changes.
set -euo pipefail
export AWS_DEFAULT_REGION=ap-northeast-2
REGISTRY="007303174696.dkr.ecr.ap-northeast-2.amazonaws.com"
aws ecr get-login-password | crane auth login "$REGISTRY" -u AWS --password-stdin

for ref in $(terraform output -json ci_mirror_images | tr -d '[]"' | tr ',' ' '); do
  crane copy "docker.io/$ref" "$REGISTRY/kovil-ci-mirror/$ref"
done

# backend/Dockerfile pins its base by digest; the mirror must serve that exact digest.
digest=$(sed -n '/eclipse-temurin:21-jdk@/s/.*@\(sha256:[0-9a-f]*\).*/\1/p' ../../../backend/Dockerfile)
crane copy "docker.io/eclipse-temurin@$digest" "$REGISTRY/kovil-ci-mirror/eclipse-temurin:21-jdk"
