-- Video del sito edodoc.it (testimonianze), gestiti dal gestionale: ogni riga collega un caso del sito (chiave = slug)
-- a un video di Cloudflare Stream. Il sito li legge da /api/pubblico/video-sito; i video devono essere pubblici
-- (senza URL firmati), perché li guarda chiunque.
CREATE TABLE video_sito (
    id            BIGSERIAL PRIMARY KEY,
    chiave        VARCHAR(120) NOT NULL UNIQUE,
    titolo        VARCHAR(200) NOT NULL,
    cloudflare_id VARCHAR(64)  NOT NULL,
    poster        VARCHAR(500),
    attivo        BOOLEAN      NOT NULL DEFAULT TRUE,
    ordine        INTEGER      NOT NULL DEFAULT 0,
    creato_il     TIMESTAMP    NOT NULL DEFAULT now(),
    aggiornato_il TIMESTAMP    NOT NULL DEFAULT now()
);

INSERT INTO video_sito (chiave, titolo, cloudflare_id, ordine) VALUES
('angelo-cambio-mindset-cambio-di-vita', 'Angelo: Cambio Mindset, Cambio di Vita', '643e9791b1cf15dc357c53015d6f57d9', 10);
