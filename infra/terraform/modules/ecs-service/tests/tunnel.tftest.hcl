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

run "tunnel_adds_health_and_cloudflared_sidecars" {
  command = plan

  variables {
    load_balanced           = false
    assign_public_ip        = true
    autoscale_on_cpu        = true
    autoscaling_min         = 1
    autoscaling_max         = 2
    tunnel_token_secret_arn = "arn:aws:secretsmanager:ap-northeast-2:123456789012:secret:kovil/test/tunnel-token-AbCdEf"
    kms_key_arn             = "arn:aws:kms:ap-northeast-2:123456789012:key/11111111-2222-3333-4444-555555555555"
  }

  assert {
    condition     = [for c in jsondecode(aws_ecs_task_definition.this.container_definitions) : c.name] == ["api", "health", "cloudflared"]
    error_message = "tunnel mode must run api, health and cloudflared containers"
  }

  assert {
    condition     = jsondecode(aws_ecs_task_definition.this.container_definitions)[0].memory == 1024 - 96 - 16
    error_message = "app container must get the task memory minus the sidecar limits"
  }

  assert {
    condition     = jsondecode(aws_ecs_task_definition.this.container_definitions)[2].dependsOn[0] == { containerName = "health", condition = "HEALTHY" }
    error_message = "cloudflared must wait for a healthy app so a new task only gets traffic when ready"
  }

  assert {
    condition     = jsondecode(aws_ecs_task_definition.this.container_definitions)[2].secrets[0].name == "TUNNEL_TOKEN"
    error_message = "tunnel token must come from Secrets Manager"
  }

  assert {
    condition     = strcontains(jsondecode(aws_ecs_task_definition.this.container_definitions)[1].healthCheck.command[1], "http://127.0.0.1:8080/actuator/health/readiness")
    error_message = "health sidecar must probe readiness on localhost"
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
}
