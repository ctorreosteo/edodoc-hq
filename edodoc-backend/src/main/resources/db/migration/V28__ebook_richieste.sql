-- Ebook gratuito dal sito (pagina /libro): ogni richiesta resta qui, con l'esito dell'email che porta il PDF in allegato.
-- La persona diventa anche un contatto dell'Email Marketing (fonte EBOOK, tag EBOOK): lo collega contatto_id.
-- stato: DA_INVIARE (appena salvata, o Gmail spento) · IN_INVIO · INVIATA · ERRORE (riprova il job finché c'è tempo)

CREATE TABLE ebook_richieste (
    id                BIGSERIAL PRIMARY KEY,
    nome              VARCHAR(80)  NOT NULL,
    email             VARCHAR(160) NOT NULL,
    contatto_id       BIGINT       NULL REFERENCES mailing_contatti (id) ON DELETE SET NULL,
    stato             VARCHAR(20)  NOT NULL DEFAULT 'DA_INVIARE',
    tentativi         INTEGER      NOT NULL DEFAULT 0,
    ultimo_errore     VARCHAR(500) NULL,
    ultimo_tentativo_il TIMESTAMP  NULL,
    inviata_il        TIMESTAMP    NULL,
    ip                VARCHAR(45)  NULL,
    creato_il         TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_ebook_richieste_stato CHECK (stato IN ('DA_INVIARE', 'IN_INVIO', 'INVIATA', 'ERRORE'))
);

CREATE INDEX idx_ebook_richieste_email ON ebook_richieste (LOWER(email), creato_il);
CREATE INDEX idx_ebook_richieste_da_inviare ON ebook_richieste (creato_il) WHERE stato IN ('DA_INVIARE', 'ERRORE');

INSERT INTO config (chiave, valore, descrizione) VALUES
('EBOOK_EMAIL_OGGETTO', 'Il tuo ebook è arrivato: Togli la pancia senza rinunce', 'Ebook dal sito: oggetto dell''email che porta il PDF in allegato')
ON CONFLICT (chiave) DO NOTHING;
