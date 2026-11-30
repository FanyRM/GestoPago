-- Migración V7: Soporte de PIN transaccional en usuarios y OTP alternativo por correo en desafíos MFA
ALTER TABLE usuarios
    ADD COLUMN IF NOT EXISTS pin_transaccional_hash VARCHAR(255);

ALTER TABLE mfa_challenges
    ADD COLUMN IF NOT EXISTS otp_correo_hash VARCHAR(64);
