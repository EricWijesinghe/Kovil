package com.kovil.system.ops;

import java.util.UUID;

/** Outcome of an ops write: applied, kill_switch_off, or change_requested with its request id. */
public record OpsWriteResult(String outcome, String key, UUID changeRequestId) {}
