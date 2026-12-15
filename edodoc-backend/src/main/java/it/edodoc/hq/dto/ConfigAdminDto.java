package it.edodoc.hq.dto;

/**
 * Una variabile della tabella {@code config} vista dalla pagina Configurazione.
 *
 * @param valore    valore attuale; {@code null} se la chiave è segreta
 * @param segreta   password, token, chiavi: il valore non si legge, si può solo sostituire
 * @param impostata il valore non è vuoto (utile per le segrete)
 * @param tipo      BOOLEANO, NUMERO, JSON, TESTO_LUNGO, TESTO: suggerisce l'editor e la validazione
 * @param bloccata  scritta dal sistema: si legge e basta
 */
public record ConfigAdminDto(Long id, String chiave, String valore, String descrizione, boolean segreta, boolean impostata,
                             int lunghezza, String tipo, boolean bloccata) {

    public record Aggiorna(String valore) {
    }
}
