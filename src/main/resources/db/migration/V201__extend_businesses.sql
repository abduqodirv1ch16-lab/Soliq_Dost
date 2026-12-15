ALTER TABLE businesses
    ADD COLUMN stir VARCHAR(32),
    ADD COLUMN activity_type VARCHAR(120),
    ADD COLUMN region VARCHAR(100),
    ADD COLUMN employee_count INTEGER,
    ADD COLUMN annual_turnover NUMERIC(18, 2),
    ADD COLUMN tax_regime VARCHAR(40);