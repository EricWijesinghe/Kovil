-- S-30: Kovil support joins a thread via POST /v1/admin/chat/escalations/{id}/messages
-- (chat:escalation:read). Admin posts are flagged so both apps show the Kovil Support label.
SET lock_timeout = '3s';

ALTER TABLE chat_message ADD COLUMN from_admin BOOLEAN NOT NULL DEFAULT false;
