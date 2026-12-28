-- Maxfiylik so'rovlari. Hisob yoki moliyaviy yozuvlarni avtomatik o'chirmaydi.
CREATE TABLE auth_privacy_requests (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    request_type VARCHAR(30) NOT NULL CHECK (request_type IN ('DELETE_ACCOUNT', 'EXPORT_DATA')),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED', 'REJECTED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Bitta hisobdan ayni turdagi bir nechta ochiq so'rov yaratilmasligi kerak.
CREATE UNIQUE INDEX uq_auth_privacy_request_pending
    ON auth_privacy_requests (user_id, request_type) WHERE status = 'PENDING';
CREATE INDEX idx_auth_privacy_requests_user_id ON auth_privacy_requests (user_id, id DESC);
