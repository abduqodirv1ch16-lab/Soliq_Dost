-- B developer: buxgalterga berilgan ruxsatlar va ularning tarixi (M10).
-- businesses jadvali V001 da mavjud; Business entity'ga bog'lanmaymiz.
CREATE TABLE accountant_access (
    id BIGSERIAL PRIMARY KEY,
    accountant_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    business_id BIGINT NOT NULL REFERENCES businesses(id) ON DELETE CASCADE,
    granted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_accountant_access_dates CHECK (revoked_at IS NULL OR revoked_at >= granted_at)
);

-- Bir buxgalter bir biznesga bir vaqtning o'zida faqat bitta faol ruxsatga ega.
-- Bekor qilingandan keyin yangi ruxsat yozuvi yaratish mumkin.
CREATE UNIQUE INDEX uq_accountant_access_active
    ON accountant_access (accountant_id, business_id) WHERE revoked_at IS NULL;

-- Tadbirkor panelidan biznes bo'yicha faol ruxsatlarni qidirish.
CREATE INDEX idx_accountant_access_business_active
    ON accountant_access (business_id) WHERE revoked_at IS NULL;
CREATE INDEX idx_accountant_access_business ON accountant_access (business_id);
CREATE INDEX idx_accountant_access_accountant ON accountant_access (accountant_id);
