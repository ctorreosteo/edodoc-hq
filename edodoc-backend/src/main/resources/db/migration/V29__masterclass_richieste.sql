-- Masterclass gratuita dal sito (pagina /masterclass): ogni richiesta resta qui, con l'esito dell'email che porta il link
-- alla lezione. La persona diventa anche un contatto dell'Email Marketing (fonte MASTERCLASS, tag MASTERCLASS).
-- stato: DA_INVIARE (appena salvata, o Gmail spento) · IN_INVIO · INVIATA · ERRORE (riprova il job finché c'è tempo)

CREATE TABLE masterclass_richieste (
    id                  BIGSERIAL PRIMARY KEY,
    nome                VARCHAR(80)  NOT NULL,
    cognome             VARCHAR(80)  NULL,
    email               VARCHAR(160) NOT NULL,
    contatto_id         BIGINT       NULL REFERENCES mailing_contatti (id) ON DELETE SET NULL,
    stato               VARCHAR(20)  NOT NULL DEFAULT 'DA_INVIARE',
    tentativi           INTEGER      NOT NULL DEFAULT 0,
    ultimo_errore       VARCHAR(500) NULL,
    ultimo_tentativo_il TIMESTAMP    NULL,
    inviata_il          TIMESTAMP    NULL,
    ip                  VARCHAR(45)  NULL,
    creato_il           TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_masterclass_richieste_stato CHECK (stato IN ('DA_INVIARE', 'IN_INVIO', 'INVIATA', 'ERRORE'))
);

CREATE INDEX idx_masterclass_richieste_email ON masterclass_richieste (LOWER(email), creato_il);
CREATE INDEX idx_masterclass_richieste_da_inviare ON masterclass_richieste (creato_il) WHERE stato IN ('DA_INVIARE', 'ERRORE');

INSERT INTO config (chiave, valore, descrizione) VALUES
('MASTERCLASS_VIDEO_URL', 'https://youtu.be/ybBpfqllnz4', 'Masterclass dal sito: link alla lezione che arriva via email a chi la chiede'),
('MASTERCLASS_EMAIL_OGGETTO', 'La tua masterclass gratuita: perché riprendi sempre il peso', 'Masterclass dal sito: oggetto dell''email con il link alla lezione')
ON CONFLICT (chiave) DO NOTHING;
