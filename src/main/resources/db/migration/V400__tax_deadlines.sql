CREATE TABLE tax_deadlines (
    id         BIGSERIAL PRIMARY KEY,
    title      VARCHAR(200) NOT NULL,
    due_date   DATE         NOT NULL,
    regime     VARCHAR(40)  NOT NULL,
    rule_id    BIGINT,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_tax_deadlines_due_date ON tax_deadlines (due_date);
CREATE INDEX idx_tax_deadlines_regime ON tax_deadlines (regime);
