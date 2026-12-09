-- S-07 measurement columns beyond chest and length (prototype s-reg-3: shoulder and sleeve).
ALTER TABLE size_chart
    ADD COLUMN shoulder_cm NUMERIC(5,1) CHECK (shoulder_cm IS NULL OR shoulder_cm >= 0),
    ADD COLUMN sleeve_cm   NUMERIC(5,1) CHECK (sleeve_cm IS NULL OR sleeve_cm >= 0);
