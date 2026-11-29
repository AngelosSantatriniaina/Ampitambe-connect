-- Baseline Phase 2 : socle minimal pour vérifier que Flyway s'applique sur PostgreSQL.
-- Les tables métier (users, roles, student_profiles, ...) arrivent avec les phases correspondantes,
-- chacune dans sa propre migration versionnée.

CREATE TABLE app_settings (
    key        VARCHAR(100) PRIMARY KEY,
    value      TEXT         NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

COMMENT ON TABLE app_settings IS 'Paramètres globaux modifiables par un SUPER_ADMIN (clé / valeur).';
