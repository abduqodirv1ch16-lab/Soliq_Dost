ALTER TABLE users ADD COLUMN email VARCHAR(255) UNIQUE;
ALTER table users ADD COLUMN phone varchar(20) unique;
ALTER table users add column locale varchar(10) not null default 'uz';
ALTER TABLE users ADD COLUMN mfa_enabled BOOLEAN not null default false;
ALTER table users ADD COLUMN mfa_secret varchar(255);
ALTER table users add column failed_attempts INTEGER not null default 0;
ALTER table users add column locked_until timestamp with time zone;
ALTER table users add constraint chk_users_email_or_phone check (email is not null or phone is not null);

