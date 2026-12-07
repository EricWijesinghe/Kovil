package com.kovil.shared.scheduling;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Names a {@code @Scheduled} method for the job-lag probe. {@link HeartbeatTaskScheduler} writes a
 * heartbeat after each successful run. {@code maxLagMinutes} is how long the job may go without a
 * successful run before the health page marks it failed.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface HeartbeatJob {

  String value();

  int maxLagMinutes() default 120;
}
