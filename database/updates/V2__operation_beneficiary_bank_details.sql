-- Apply once to existing PostgreSQL databases before deploying the updated application.
-- The operation table remains the existing third business table; no new table is created.

ALTER TABLE operation
    ADD COLUMN IF NOT EXISTS banque_beneficiaire VARCHAR(150),
    ADD COLUMN IF NOT EXISTS iban_beneficiaire VARCHAR(34),
    ADD COLUMN IF NOT EXISTS bic_beneficiaire VARCHAR(11),
    ADD COLUMN IF NOT EXISTS numero_compte_beneficiaire VARCHAR(40);
