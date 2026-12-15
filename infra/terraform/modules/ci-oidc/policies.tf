locals {
  regional    = "${var.region}:${local.account_id}"
  secrets_arn = "arn:aws:secretsmanager:${var.region}:${local.account_id}:secret:${var.secrets_prefix}/*"
  # Shared account (DODA, see docs/00-decisions.md ADR-046): other projects live here. Mutations are scoped by
  # name prefix, or by the Project=KOVIL tag where the service has no name-based ARN.
  kovil_tag = "KOVIL"
}

# Apply role: verb-scoped, region-locked where possible, name/tag-scoped for every mutation.
# Remaining account-wide gaps (docs/DEPLOY.md, risks): CloudFront, Backup, and create-only EC2/KMS calls.
data "aws_iam_policy_document" "apply" {
  statement {
    sid = "ReadAll"
    actions = [
      "ec2:Describe*", "elasticloadbalancing:Describe*", "ecs:Describe*", "ecs:List*",
      "rds:Describe*", "rds:ListTagsForResource", "sqs:GetQueueAttributes", "sqs:ListQueues",
      "sqs:ListQueueTags", "sns:Get*", "sns:List*", "logs:Describe*", "cloudwatch:Describe*",
      "cloudwatch:GetDashboard", "cloudwatch:ListTagsForResource", "kms:Describe*", "kms:List*",
      "kms:GetKeyPolicy", "kms:GetKeyRotationStatus", "secretsmanager:Describe*",
      "secretsmanager:GetResourcePolicy", "secretsmanager:List*", "elasticache:Describe*",
      "elasticache:ListTagsForResource", "backup:Describe*", "backup:List*", "backup:GetBackupPlan",
      "backup:GetBackupSelection", "backup:GetBackupVaultAccessPolicy", "budgets:Describe*",
      "budgets:View*", "cloudfront:Get*", "cloudfront:List*", "acm:Describe*", "acm:List*",
      "acm:GetCertificate", "iam:Get*", "iam:List*", "s3:GetBucket*", "s3:ListAllMyBuckets",
    ]
    resources = ["*"]
  }

  # ECS service autoscaling (API). Application Auto Scaling has no name-based ARN for scalable targets: region-locked.
  statement {
    sid       = "AppAutoScalingRegion"
    actions   = ["application-autoscaling:*"]
    resources = ["*"]
    condition {
      test     = "StringEquals"
      variable = "aws:RequestedRegion"
      values   = [var.region]
    }
  }

  # EC2 create calls cannot be tag-conditioned for every resource type, so they are region-locked only.
  statement {
    sid       = "Ec2Create"
    actions   = ["ec2:Create*", "ec2:AllocateAddress", "ec2:CreateTags"]
    resources = ["*"]
    condition {
      test     = "StringEquals"
      variable = "aws:RequestedRegion"
      values   = [var.region]
    }
  }

  # Changing or deleting existing EC2 objects requires the KOVIL tag on the target (protects the other project's VPCs).
  statement {
    sid = "Ec2MutateTagged"
    actions = [
      "ec2:Delete*", "ec2:Modify*", "ec2:Attach*", "ec2:Detach*", "ec2:Associate*", "ec2:Disassociate*",
      "ec2:Authorize*", "ec2:Revoke*", "ec2:ReleaseAddress", "ec2:Enable*", "ec2:Disable*", "ec2:Replace*",
      "ec2:DeleteTags",
    ]
    resources = ["*"]
    condition {
      test     = "StringEquals"
      variable = "aws:ResourceTag/Project"
      values   = [local.kovil_tag]
    }
    condition {
      test     = "StringEquals"
      variable = "aws:RequestedRegion"
      values   = [var.region]
    }
  }

  # Adding a rule authorizes against two resource types. The group must carry Project=KOVIL, and the rule ARN (untagged)
  # is region-locked. IAM needs both to match, so rules can only be added to KOVIL-tagged groups.
  statement {
    sid       = "Ec2RuleOnKovilGroup"
    actions   = ["ec2:AuthorizeSecurityGroupIngress", "ec2:AuthorizeSecurityGroupEgress"]
    resources = ["arn:aws:ec2:${var.region}:${local.account_id}:security-group/*"]
    condition {
      test     = "StringEquals"
      variable = "aws:ResourceTag/Project"
      values   = [local.kovil_tag]
    }
  }

  statement {
    sid       = "Ec2RuleRegionLocked"
    actions   = ["ec2:AuthorizeSecurityGroupIngress", "ec2:AuthorizeSecurityGroupEgress"]
    resources = ["arn:aws:ec2:${var.region}:${local.account_id}:security-group-rule/*"]
    condition {
      test     = "StringEquals"
      variable = "aws:RequestedRegion"
      values   = [var.region]
    }
  }

  # Task definitions have no name-based ARN before registration.
  statement {
    sid       = "EcsTaskDefinitions"
    actions   = ["ecs:RegisterTaskDefinition", "ecs:DeregisterTaskDefinition"]
    resources = ["*"]
  }

  statement {
    sid       = "ElbStack"
    actions   = ["elasticloadbalancing:*"]
    resources = ["arn:aws:elasticloadbalancing:${local.regional}:loadbalancer/app/${var.stack_prefix}-*/*", "arn:aws:elasticloadbalancing:${local.regional}:targetgroup/${var.stack_prefix}-*/*", "arn:aws:elasticloadbalancing:${local.regional}:listener/app/${var.stack_prefix}-*/*", "arn:aws:elasticloadbalancing:${local.regional}:listener-rule/app/${var.stack_prefix}-*/*"]
  }

  statement {
    sid       = "EcsStack"
    actions   = ["ecs:*"]
    resources = ["arn:aws:ecs:${local.regional}:cluster/${var.stack_prefix}", "arn:aws:ecs:${local.regional}:service/${var.stack_prefix}/*", "arn:aws:ecs:${local.regional}:task-definition/${var.stack_prefix}-*:*"]
  }

  statement {
    sid     = "RdsStack"
    actions = ["rds:*"]
    # Exact names of modules/rds-postgres (kovil-prod, kovil-prod-replica-N, kovil-prod-pg17, kovil-prod-final), not
    # kovil-prod-*: the account already runs an unmanaged kovil-prod-mysql instance.
    resources = ["arn:aws:rds:${local.regional}:db:${var.stack_prefix}", "arn:aws:rds:${local.regional}:db:${var.stack_prefix}-replica-*", "arn:aws:rds:${local.regional}:subgrp:${var.stack_prefix}", "arn:aws:rds:${local.regional}:og:default:postgres-*", "arn:aws:rds:${local.regional}:pg:${var.stack_prefix}-pg*", "arn:aws:rds:${local.regional}:snapshot:${var.stack_prefix}-final", "arn:aws:rds:${local.regional}:snapshot:rds:${var.stack_prefix}-2*"]
  }

  statement {
    sid       = "ElastiCacheStack"
    actions   = ["elasticache:*"]
    resources = ["arn:aws:elasticache:${local.regional}:replicationgroup:${var.stack_prefix}", "arn:aws:elasticache:${local.regional}:subnetgroup:${var.stack_prefix}-*", "arn:aws:elasticache:${local.regional}:cluster:${var.stack_prefix}-*", "arn:aws:elasticache:${local.regional}:parametergroup:${var.stack_prefix}-*"]
  }

  statement {
    sid       = "S3Stack"
    actions   = ["s3:*"]
    resources = ["arn:aws:s3:::${var.stack_prefix}-*", "arn:aws:s3:::${var.stack_prefix}-*/*"]
  }

  statement {
    sid       = "SqsSnsStack"
    actions   = ["sqs:*", "sns:*"]
    resources = ["arn:aws:sqs:${local.regional}:${var.stack_prefix}-*", "arn:aws:sns:${local.regional}:${var.stack_prefix}-*"]
  }

  statement {
    sid       = "LogsStack"
    actions   = ["logs:*"]
    resources = ["arn:aws:logs:${local.regional}:log-group:/kovil/*", "arn:aws:logs:${local.regional}:log-group:/kovil/*:*"]
  }

  statement {
    sid       = "SecretsStack"
    actions   = ["secretsmanager:*"]
    resources = [local.secrets_arn, "arn:aws:secretsmanager:${local.regional}:secret:rds!db-*"]
  }

  statement {
    sid       = "CloudWatchAlarmsDashboards"
    actions   = ["cloudwatch:*"]
    resources = ["arn:aws:cloudwatch:*:${local.account_id}:alarm:${var.stack_prefix}-*", "arn:aws:cloudwatch:*:${local.account_id}:dashboard/${var.stack_prefix}*"]
  }

  statement {
    sid       = "BudgetStack"
    actions   = ["budgets:*"]
    resources = ["arn:aws:budgets::${local.account_id}:budget/${var.stack_prefix}-*"]
  }

  # Account-wide services with no name-based ARN before create. Review at each change (docs/DEPLOY.md).
  statement {
    sid       = "CdnBackupAccountWide"
    actions   = ["cloudfront:*", "backup:*"]
    resources = ["*"]
  }

  # KMS: create only with the KOVIL tag; change keys and aliases only when the target key is tagged KOVIL.
  statement {
    sid       = "KmsCreateTagged"
    actions   = ["kms:CreateKey", "kms:TagResource"]
    resources = ["*"]
    condition {
      test     = "StringEquals"
      variable = "aws:RequestTag/Project"
      values   = [local.kovil_tag]
    }
  }

  statement {
    sid = "KmsMutateTagged"
    actions = [
      "kms:Enable*", "kms:Disable*", "kms:Put*", "kms:Schedule*", "kms:UntagResource",
      "kms:UpdateKeyDescription", "kms:Encrypt", "kms:Decrypt", "kms:ReEncrypt*", "kms:GenerateDataKey*",
      "kms:CreateGrant", "kms:RetireGrant", "kms:RevokeGrant", "kms:CreateAlias", "kms:UpdateAlias", "kms:DeleteAlias",
    ]
    resources = ["*"]
    condition {
      test     = "StringEquals"
      variable = "aws:ResourceTag/Project"
      values   = [local.kovil_tag]
    }
  }

  # IAM: only roles named for this stack. With a boundary configured, a role can only be created (or re-bounded) with
  # that boundary, so attaching a broad policy to a stack role cannot escape the cost guardrail.
  statement {
    sid = "IamStackRoles"
    actions = [
      "iam:DeleteRole", "iam:UpdateRole", "iam:UpdateAssumeRolePolicy", "iam:TagRole",
      "iam:UntagRole", "iam:AttachRolePolicy", "iam:DetachRolePolicy", "iam:PutRolePolicy",
      "iam:DeleteRolePolicy",
    ]
    resources = ["arn:aws:iam::${local.account_id}:role/${var.stack_prefix}-*"]
  }

  statement {
    sid       = "IamStackRolesWithBoundary"
    actions   = ["iam:CreateRole", "iam:PutRolePermissionsBoundary"]
    resources = ["arn:aws:iam::${local.account_id}:role/${var.stack_prefix}-*"]
    condition {
      test     = "StringEquals"
      variable = "iam:PermissionsBoundary"
      values   = [var.permissions_boundary_arn]
    }
  }

  # A stack-named role created outside terraform (no boundary) must not be widened: policy changes need the boundary
  # (negated operator: a role with no boundary matches and is denied) ...
  statement {
    sid       = "DenyPolicyChangesOnUnboundedRoles"
    effect    = "Deny"
    actions   = ["iam:AttachRolePolicy", "iam:DetachRolePolicy", "iam:PutRolePolicy", "iam:DeleteRolePolicy"]
    resources = ["arn:aws:iam::${local.account_id}:role/${var.stack_prefix}-*"]
    condition {
      test     = "StringNotEquals"
      variable = "iam:PermissionsBoundary"
      values   = [var.permissions_boundary_arn]
    }
  }

  # ... and trust or deletion changes need this stack's tag (provider default_tags).
  statement {
    sid       = "DenyTrustChangesOnForeignRoles"
    effect    = "Deny"
    actions   = ["iam:UpdateAssumeRolePolicy", "iam:UpdateRole", "iam:DeleteRole"]
    resources = ["arn:aws:iam::${local.account_id}:role/${var.stack_prefix}-*"]
    condition {
      test     = "StringNotEquals"
      variable = "aws:ResourceTag/stack"
      values   = [var.stack_prefix]
    }
  }

  statement {
    sid       = "DenyBoundaryRemoval"
    effect    = "Deny"
    actions   = ["iam:DeleteRolePermissionsBoundary", "iam:DeleteUserPermissionsBoundary"]
    resources = ["*"]
  }

  # Workloads in the same account that this stack does not manage (runbook "existing" line). Never modified.
  dynamic "statement" {
    for_each = length(var.protected_resource_arns) == 0 ? [] : [1]
    content {
      sid         = "DenyUnmanagedWorkloads"
      effect      = "Deny"
      not_actions = ["ec2:Describe*", "rds:Describe*", "rds:ListTagsForResource", "elasticache:Describe*", "elasticache:ListTagsForResource"]
      resources   = var.protected_resource_arns
    }
  }

  dynamic "statement" {
    for_each = length(var.protected_vpc_arns) == 0 ? [] : [1]
    content {
      sid    = "DenyUnmanagedVpcs"
      effect = "Deny"
      actions = [
        "ec2:Delete*", "ec2:Modify*", "ec2:Attach*", "ec2:Detach*", "ec2:Associate*", "ec2:Disassociate*",
        "ec2:Authorize*", "ec2:Revoke*", "ec2:Replace*", "ec2:Create*",
      ]
      resources = ["*"]
      condition {
        test     = "ArnEquals"
        variable = "ec2:Vpc"
        values   = var.protected_vpc_arns
      }
    }
  }

  statement {
    sid    = "DenyEc2Instances"
    effect = "Deny"
    actions = [
      "ec2:RunInstances", "ec2:StartInstances", "ec2:StopInstances", "ec2:RebootInstances", "ec2:TerminateInstances",
      "ec2:ModifyInstanceAttribute",
    ]
    resources = ["*"]
  }

  statement {
    sid       = "IamPassStackRoles"
    actions   = ["iam:PassRole"]
    resources = ["arn:aws:iam::${local.account_id}:role/${var.stack_prefix}-*"]
    condition {
      test     = "StringEquals"
      variable = "iam:PassedToService"
      values   = ["ecs-tasks.amazonaws.com", "backup.amazonaws.com"]
    }
  }

  statement {
    sid       = "IamServiceLinkedRoles"
    actions   = ["iam:CreateServiceLinkedRole"]
    resources = ["arn:aws:iam::${local.account_id}:role/aws-service-role/*"]
    condition {
      test     = "StringEquals"
      variable = "iam:AWSServiceName"
      values   = ["ecs.amazonaws.com", "application-autoscaling.amazonaws.com", "elasticloadbalancing.amazonaws.com", "rds.amazonaws.com", "elasticache.amazonaws.com", "cloudfront.amazonaws.com"]
    }
  }
}

# Deploy: release workflow only. Updates the API service, runs the migrate task, pulls the digest.
data "aws_iam_policy_document" "deploy" {
  # Image updates of the existing service only: read, register a new revision (no resource of its own), point the
  # service at it. No CreateService, RunTask, StopTask, DeleteService or tagging.
  statement {
    sid       = "EcsRead"
    actions   = ["ecs:DescribeServices", "ecs:DescribeTaskDefinition"]
    resources = ["*"]
  }

  statement {
    sid       = "EcsRegisterRevision"
    actions   = ["ecs:RegisterTaskDefinition"]
    resources = ["*"]
    condition {
      test     = "StringEquals"
      variable = "aws:RequestedRegion"
      values   = [var.region]
    }
  }

  statement {
    sid       = "EcsUpdateExistingService"
    actions   = ["ecs:UpdateService"]
    resources = [for s in var.ecs_service_names : "arn:aws:ecs:${local.regional}:service/${var.stack_prefix}/${s}"]
  }

  statement {
    sid       = "PassTaskRoles"
    actions   = ["iam:PassRole"]
    resources = ["arn:aws:iam::${local.account_id}:role/${var.stack_prefix}-*"]
    condition {
      test     = "StringEquals"
      variable = "iam:PassedToService"
      values   = ["ecs-tasks.amazonaws.com"]
    }
  }

  statement {
    sid       = "EcrAuth"
    actions   = ["ecr:GetAuthorizationToken"]
    resources = ["*"]
  }

  statement {
    sid       = "EcrPullRepo"
    actions   = ["ecr:BatchCheckLayerAvailability", "ecr:BatchGetImage", "ecr:GetDownloadUrlForLayer", "ecr:DescribeImages"]
    resources = ["arn:aws:ecr:${local.regional}:repository/${var.ecr_repository_name}"]
  }
}

# Build: push the sha-tagged image only.
data "aws_iam_policy_document" "build" {
  statement {
    sid       = "EcrAuth"
    actions   = ["ecr:GetAuthorizationToken"]
    resources = ["*"]
  }

  statement {
    sid = "EcrPushRepo"
    actions = [
      "ecr:BatchCheckLayerAvailability", "ecr:BatchGetImage", "ecr:GetDownloadUrlForLayer",
      "ecr:DescribeImages", "ecr:InitiateLayerUpload", "ecr:UploadLayerPart",
      "ecr:CompleteLayerUpload", "ecr:PutImage",
    ]
    resources = ["arn:aws:ecr:${local.regional}:repository/${var.ecr_repository_name}"]
  }
}
