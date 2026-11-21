-- Chiamata conoscitiva dal sito: si prenota al massimo fino a 11 giorni dopo domani, contando dal giorno in cui la
-- persona prenota (oggi + 12, compreso). Da qui CONOSCITIVA_GIORNI indica l'ultimo giorno, compreso, contato da oggi.
UPDATE config
SET valore = '12',
    descrizione = 'Chiamata conoscitiva dal sito: ultimo giorno prenotabile, contato da oggi e compreso (12 = fino a 11 giorni dopo domani)'
WHERE chiave = 'CONOSCITIVA_GIORNI';
