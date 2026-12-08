-- Kovil help request on a rejected claim (#216). Starts the 10-business-day escalation timer (#217).
ALTER TABLE return_request ADD COLUMN help_requested_at TIMESTAMPTZ;
