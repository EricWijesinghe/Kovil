# Offline plan tests. A real (credential-less) aws provider renders the policy documents locally; the only data source
# that would call AWS (caller identity) is overridden. No AWS calls.
provider "aws" {
  region                      = "ap-northeast-2"
  access_key                  = "test"
  secret_key                  = "test"
  skip_credentials_validation = true
  skip_requesting_account_id  = true
  skip_metadata_api_check     = true
  skip_region_validation      = true
}

override_data {
  target = data.aws_caller_identity.current
  values = { account_id = "123456789012" }
}

variables {
  github_repo                 = "example/kovil"
  state_bucket_arn            = "arn:aws:s3:::kovil-tfstate-123456789012"
  state_kms_key_arn           = "arn:aws:kms:ap-northeast-2:123456789012:key/11111111-2222-3333-4444-555555555555"
  create_github_oidc_provider = true
  permissions_boundary_arn    = "arn:aws:iam::123456789012:policy/kovil-cost-guardrail"
  protected_resource_arns     = ["arn:aws:rds:ap-northeast-2:123456789012:db:kovil-prod-mysql"]
}

run "every_role_has_the_guardrail_boundary" {
  command = plan

  assert {
    condition = alltrue([for r in [aws_iam_role.plan, aws_iam_role.apply, aws_iam_role.deploy, aws_iam_role.build] :
    r.permissions_boundary == "arn:aws:iam::123456789012:policy/kovil-cost-guardrail"])
    error_message = "plan, apply, deploy and build roles must use the cost guardrail as permissions boundary"
  }
}

run "apply_role_creates_roles_only_with_the_boundary" {
  command = plan

  assert {
    condition = !contains(flatten([for s in jsondecode(data.aws_iam_policy_document.apply.json).Statement :
    s.Action if s.Sid == "IamStackRoles"]), "iam:CreateRole")
    error_message = "CreateRole must not be granted without the boundary condition"
  }

  assert {
    condition = [for s in jsondecode(data.aws_iam_policy_document.apply.json).Statement :
      s.Condition.StringEquals["iam:PermissionsBoundary"] if s.Sid == "IamStackRolesWithBoundary"
    ] == ["arn:aws:iam::123456789012:policy/kovil-cost-guardrail"]
    error_message = "CreateRole / PutRolePermissionsBoundary must require the guardrail boundary"
  }

  assert {
    condition = length([for s in jsondecode(data.aws_iam_policy_document.apply.json).Statement :
    s if s.Sid == "DenyBoundaryRemoval" && s.Effect == "Deny"]) == 1
    error_message = "removing a permissions boundary must be denied"
  }
}

run "apply_role_never_touches_unmanaged_workloads" {
  command = plan

  assert {
    condition = flatten([for s in jsondecode(data.aws_iam_policy_document.apply.json).Statement :
      s.Resource if s.Sid == "DenyUnmanagedWorkloads" && s.Effect == "Deny"
    ]) == ["arn:aws:rds:ap-northeast-2:123456789012:db:kovil-prod-mysql"]
    error_message = "protected resources must be explicitly denied"
  }

  assert {
    condition = !contains(flatten([for s in jsondecode(data.aws_iam_policy_document.apply.json).Statement :
    s.Resource if s.Sid == "RdsStack"]), "arn:aws:rds:ap-northeast-2:123456789012:db:kovil-prod-*")
    error_message = "the RDS grant must not match kovil-prod-* (the unmanaged kovil-prod-mysql)"
  }
}
