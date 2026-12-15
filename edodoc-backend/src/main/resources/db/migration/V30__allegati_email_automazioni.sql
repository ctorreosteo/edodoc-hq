-- File allegati alle email delle automazioni (per esempio il PDF del libro nella prima email di "Dal libro alla
-- videochiamata"). Il contenuto sta nel database, come gli allegati dei task: partono con ogni invio di quell'email
-- e con le prove dall'editor. Eliminando l'email se ne vanno anche i suoi allegati.
CREATE TABLE mailing_automazioni_email_allegati (
    id            BIGSERIAL PRIMARY KEY,
    email_id      BIGINT       NOT NULL REFERENCES mailing_automazioni_email (id) ON DELETE CASCADE,
    nome_file     VARCHAR(255) NOT NULL,
    content_type  VARCHAR(150) NOT NULL,
    dimensione    BIGINT       NOT NULL,
    contenuto     BYTEA        NOT NULL,
    creato_il     TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX idx_mailing_automazioni_email_allegati_email ON mailing_automazioni_email_allegati (email_id);
