-- S-25 translated chat: each message keeps its original body plus the translation for the other party.
-- translated_body NULL = no translation (provider fallback, same-language or unsupported locale).
ALTER TABLE chat_message
    ADD COLUMN translated_body   TEXT,
    ADD COLUMN translated_locale TEXT CHECK (translated_locale IN ('en', 'ko')),
    ADD CONSTRAINT chat_message_translation_pair CHECK ((translated_body IS NULL) = (translated_locale IS NULL));
