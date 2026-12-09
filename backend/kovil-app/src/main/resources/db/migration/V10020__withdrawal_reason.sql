-- Why a buyer left (C-74 withdrawal screen). Optional; the CHECK keeps the stored set to the four screen choices.
ALTER TABLE users ADD COLUMN withdrawal_reason TEXT
  CHECK (withdrawal_reason IN ('NOT_USING','LEAVING_KOREA','DELIVERY_PROBLEM','OTHER'));
