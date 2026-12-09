-- Translated copy of a chat message in the other party's language (C-31). NULL when no translation exists.
ALTER TABLE chat_message ADD COLUMN translated_body TEXT;
