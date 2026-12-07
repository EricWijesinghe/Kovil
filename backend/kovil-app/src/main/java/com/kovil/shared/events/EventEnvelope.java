package com.kovil.shared.events;

import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Wire format on SQS. {@code id} is the outbox row id and the consumer dedupe key. */
record EventEnvelope(UUID id, String type, JsonNode payload) {}
