# Offline plan tests (mock provider, no AWS calls): container layout with and without the Cloudflare Tunnel sidecars.
mock_provider "aws" {
  mock_data "aws_caller_identity" {
    defaults = { account_id = "123456789012" }
  }
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{\"Version\":\"2012-10-17\",\"Statement\":[]}" }
  }
}

mock_provider "random" {}

variables {
  env                        = "test"
  vpc_id                     = "vpc-0123456789abcdef0"
  database_security_group_id = "sg-0123456789abcdef0"
  public_subnet_ids          = ["subnet-0a", "subnet-0b"]
  private_subnet_ids         = ["subnet-1a", "subnet-1b"]
  image                      = "123456789012.dkr.ecr.ap-northeast-2.amazonaws.com/kovil-api@sha256:0000000000000000000000000000000000000000000000000000000000000000"
  memory                     = 1024
  desired_count              = 1
}

run "tunnel_adds_edge_tools_and_cloudflared" {
  command = plan

  variables {
    load_balanced           = false
    assign_public_ip        = true
    autoscale_on_cpu        = true
    autoscaling_min         = 1
    autoscaling_max         = 2
    cloudflare_tunnel       = true
    tunnel_token_secret_arn = "arn:aws:secretsmanager:ap-northeast-2:123456789012:secret:kovil/test/tunnel-token-AbCdEf"
    kms_key_arn             = "arn:aws:kms:ap-northeast-2:123456789012:key/11111111-2222-3333-4444-555555555555"
  }

  assert {
    condition     = [for c in jsondecode(aws_ecs_task_definition.this.container_definitions) : c.name] == ["api", "edge-tools", "cloudflared"]
    error_message = "tunnel mode must run api, edge-tools and cloudflared containers"
  }

  assert {
    condition     = jsondecode(aws_ecs_task_definition.this.container_definitions)[0].memory == 1024 - 96 - 16
    error_message = "app container must get the task memory minus the sidecar limits"
  }

  assert {
    condition     = jsondecode(aws_ecs_task_definition.this.container_definitions)[1].essential == false
    error_message = "edge-tools is a run-once init container"
  }

  assert {
    condition = jsondecode(aws_ecs_task_definition.this.container_definitions)[2].dependsOn == [
      { containerName = "edge-tools", condition = "SUCCESS" },
      { containerName = "api", condition = "START" },
    ]
    error_message = "cloudflared waits only for the init copy and app start (no HEALTHY dependency: Fargate caps that wait at 120 s)"
  }

  assert {
    condition     = strcontains(jsondecode(aws_ecs_task_definition.this.container_definitions)[2].command[0], "until /edge-tools/busybox wget -q -T 3 -O /dev/null http://127.0.0.1:8080/actuator/health/readiness")
    error_message = "cloudflared must wait for app readiness before joining the tunnel"
  }

  assert {
    condition     = contains(jsondecode(aws_ecs_task_definition.this.container_definitions)[2].healthCheck.command, "http://127.0.0.1:8080/actuator/health/readiness")
    error_message = "the connector health check must probe app readiness so a hung app gets the task replaced"
  }

  assert {
    condition     = jsondecode(aws_ecs_task_definition.this.container_definitions)[2].secrets[0].name == "TUNNEL_TOKEN"
    error_message = "tunnel token must come from Secrets Manager"
  }

  assert {
    condition     = length(aws_vpc_security_group_egress_rule.task_tunnel) == 2
    error_message = "cloudflared needs egress on 7844 TCP and UDP"
  }

  assert {
    condition     = one(aws_ecs_task_definition.this.volume[*].name) == "edge-tools"
    error_message = "edge-tools volume must exist"
  }

  assert {
    condition     = length(aws_lb.this) == 0 && length(aws_vpc_security_group_ingress_rule.task_from_alb) == 0
    error_message = "tunnel mode must not create an ALB or any task ingress"
  }

  assert {
    condition     = length(aws_appautoscaling_policy.cpu) == 1 && length(aws_appautoscaling_policy.requests) == 0
    error_message = "tunnel mode scales on CPU only"
  }

  assert {
    condition     = length(aws_kms_key.logs) == 0
    error_message = "a shared stack key must replace the per-service log key"
  }
}

run "default_has_single_container" {
  command = plan

  assert {
    condition     = [for c in jsondecode(aws_ecs_task_definition.this.container_definitions) : c.name] == ["api"]
    error_message = "without a tunnel the task has only the app container"
  }

  assert {
    condition     = !contains(keys(jsondecode(aws_ecs_task_definition.this.container_definitions)[0]), "memory")
    error_message = "without sidecars the app container has no hard memory limit (unchanged task definition)"
  }

  assert {
    condition     = length(aws_kms_key.logs) == 1
    error_message = "without kms_key_arn the module creates its own log key"
  }

  assert {
    condition     = length(aws_vpc_security_group_egress_rule.task_tunnel) == 0 && length(aws_ecs_task_definition.this.volume) == 0
    error_message = "without a tunnel there is no 7844 egress and no tools volume"
  }
}

run "tunnel_rejects_too_little_app_memory" {
  command = plan

  variables {
    load_balanced           = false
    cloudflare_tunnel       = true
    tunnel_token_secret_arn = "arn:aws:secretsmanager:ap-northeast-2:123456789012:secret:kovil/test/tunnel-token-AbCdEf"
    cpu                     = 256
    memory                  = 512
  }

  expect_failures = [aws_ecs_task_definition.this]
}

run "task_roles_use_the_permissions_boundary" {
  command = plan

  variables {
    permissions_boundary_arn = "arn:aws:iam::123456789012:policy/kovil-cost-guardrail"
  }

  assert {
    condition = (aws_iam_role.exec.permissions_boundary == "arn:aws:iam::123456789012:policy/kovil-cost-guardrail"
    && aws_iam_role.task.permissions_boundary == "arn:aws:iam::123456789012:policy/kovil-cost-guardrail")
    error_message = "execution and task roles must carry the cost guardrail boundary"
  }
}
