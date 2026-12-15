# Target tracking on service CPU. desired_count is ignored after create so autoscaling owns the count.
resource "aws_appautoscaling_target" "this" {
  count              = var.load_balanced || var.autoscale_on_cpu || var.queue_name != null ? 1 : 0
  service_namespace  = "ecs"
  resource_id        = "service/${local.cluster_name}/${aws_ecs_service.this.name}"
  scalable_dimension = "ecs:service:DesiredCount"
  min_capacity       = var.autoscaling_min
  max_capacity       = var.autoscaling_max
}

resource "aws_appautoscaling_policy" "cpu" {
  count              = var.load_balanced || var.autoscale_on_cpu ? 1 : 0
  name               = "${local.name}-cpu"
  policy_type        = "TargetTrackingScaling"
  service_namespace  = aws_appautoscaling_target.this[0].service_namespace
  resource_id        = aws_appautoscaling_target.this[0].resource_id
  scalable_dimension = aws_appautoscaling_target.this[0].scalable_dimension

  target_tracking_scaling_policy_configuration {
    target_value       = var.autoscaling_cpu_target
    scale_in_cooldown  = 300
    scale_out_cooldown = 60
    predefined_metric_specification {
      predefined_metric_type = "ECSServiceAverageCPUUtilization"
    }
  }
}

# API: request rate per task at the ALB. Scales out before CPU saturates on I/O-bound traffic.
resource "aws_appautoscaling_policy" "requests" {
  count              = var.load_balanced ? 1 : 0
  name               = "${local.name}-requests"
  policy_type        = "TargetTrackingScaling"
  service_namespace  = aws_appautoscaling_target.this[0].service_namespace
  resource_id        = aws_appautoscaling_target.this[0].resource_id
  scalable_dimension = aws_appautoscaling_target.this[0].scalable_dimension

  target_tracking_scaling_policy_configuration {
    target_value       = var.autoscaling_request_target
    scale_in_cooldown  = 300
    scale_out_cooldown = 60
    predefined_metric_specification {
      predefined_metric_type = "ALBRequestCountPerTarget"
      resource_label         = "${one(aws_lb.this[*].arn_suffix)}/${one(aws_lb_target_group.api[*].arn_suffix)}"
    }
  }
}

# Worker: step scaling on SQS backlog. Alarms are created only when queue_name is set.
resource "aws_appautoscaling_policy" "queue_out" {
  count              = var.queue_name != null ? 1 : 0
  name               = "${local.name}-queue-out"
  policy_type        = "StepScaling"
  service_namespace  = aws_appautoscaling_target.this[0].service_namespace
  resource_id        = aws_appautoscaling_target.this[0].resource_id
  scalable_dimension = aws_appautoscaling_target.this[0].scalable_dimension

  step_scaling_policy_configuration {
    adjustment_type         = "ChangeInCapacity"
    cooldown                = 120
    metric_aggregation_type = "Maximum"
    step_adjustment {
      metric_interval_lower_bound = 0
      metric_interval_upper_bound = 900
      scaling_adjustment          = 1
    }
    step_adjustment {
      metric_interval_lower_bound = 900
      scaling_adjustment          = 3
    }
  }
}

resource "aws_appautoscaling_policy" "queue_in" {
  count              = var.queue_name != null ? 1 : 0
  name               = "${local.name}-queue-in"
  policy_type        = "StepScaling"
  service_namespace  = aws_appautoscaling_target.this[0].service_namespace
  resource_id        = aws_appautoscaling_target.this[0].resource_id
  scalable_dimension = aws_appautoscaling_target.this[0].scalable_dimension

  step_scaling_policy_configuration {
    adjustment_type         = "ChangeInCapacity"
    cooldown                = 300
    metric_aggregation_type = "Maximum"
    step_adjustment {
      metric_interval_upper_bound = 0
      scaling_adjustment          = -1
    }
  }
}

resource "aws_cloudwatch_metric_alarm" "queue_high" {
  count               = var.queue_name != null ? 1 : 0
  alarm_name          = "${local.name}-queue-high"
  namespace           = "AWS/SQS"
  metric_name         = "ApproximateNumberOfMessagesVisible"
  dimensions          = { QueueName = var.queue_name }
  statistic           = "Maximum"
  period              = 60
  evaluation_periods  = 2
  comparison_operator = "GreaterThanThreshold"
  threshold           = var.queue_scale_out_threshold
  alarm_actions       = [aws_appautoscaling_policy.queue_out[0].arn]
}

resource "aws_cloudwatch_metric_alarm" "queue_low" {
  count               = var.queue_name != null ? 1 : 0
  alarm_name          = "${local.name}-queue-low"
  namespace           = "AWS/SQS"
  metric_name         = "ApproximateNumberOfMessagesVisible"
  dimensions          = { QueueName = var.queue_name }
  statistic           = "Maximum"
  period              = 300
  evaluation_periods  = 3
  comparison_operator = "LessThanOrEqualToThreshold"
  threshold           = 10
  alarm_actions       = [aws_appautoscaling_policy.queue_in[0].arn]
}
