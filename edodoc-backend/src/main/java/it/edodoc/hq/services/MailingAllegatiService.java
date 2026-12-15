package it.edodoc.hq.services;

import it.edodoc.hq.dto.MailingDto;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Allegati delle email di automazione: si caricano dall'editor dell'email e partono con ogni invio di quell'email
 * (e con le prove). Il contenuto sta nel database: si legge solo quando si compone un messaggio o si scarica il file.
 *
 * <p>Limiti pensati per la consegna: Gmail accetta messaggi fino a 25 MB e la codifica degli allegati li ingrandisce
 * di circa un terzo, quindi al massimo 15 MB in tutto per email, 5 file.
 */
@Service
public class MailingAllegatiService {

    static final long MAX_TOTALE = 15L * 1024 * 1024;
    static final int MAX_FILE = 5;

    /** Un file pronto da allegare al messaggio. */
    public record File(String nome, String contentType, byte[] contenuto) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public MailingAllegatiService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<MailingDto.AllegatoEmail> elenco(long automazioneId, long emailId) {
        verificaEmail(automazioneId, emailId);
        return elencoDi(emailId);
    }

    private List<MailingDto.AllegatoEmail> elencoDi(long emailId) {
        return jdbc.query("SELECT id, nome_file, content_type, dimensione FROM mailing_automazioni_email_allegati "
                        + "WHERE email_id = :e ORDER BY id",
                Map.of("e", emailId),
                (rs, i) -> new MailingDto.AllegatoEmail(rs.getLong("id"), rs.getString("nome_file"),
                        rs.getString("content_type"), rs.getLong("dimensione")));
    }

    @Transactional
    public List<MailingDto.AllegatoEmail> carica(long automazioneId, long emailId, MultipartFile file) {
        verificaEmail(automazioneId, emailId);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Il file è vuoto");
        }
        List<MailingDto.AllegatoEmail> presenti = elencoDi(emailId);
        if (presenti.size() >= MAX_FILE) {
            throw new IllegalArgumentException("Al massimo " + MAX_FILE + " allegati per email");
        }
        long totale = presenti.stream().mapToLong(MailingDto.AllegatoEmail::dimensione).sum() + file.getSize();
        if (totale > MAX_TOTALE) {
            throw new IllegalArgumentException("Gli allegati di un'email possono pesare al massimo 15 MB in tutto");
        }
        byte[] contenuto;
        try {
            contenuto = file.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("File non leggibile: " + e.getMessage());
        }
        jdbc.update("INSERT INTO mailing_automazioni_email_allegati (email_id, nome_file, content_type, dimensione, contenuto) "
                        + "VALUES (:e, :n, :t, :d, :c)",
                new MapSqlParameterSource("e", emailId)
                        .addValue("n", nomeFile(file.getOriginalFilename()))
                        .addValue("t", tipo(file.getContentType()))
                        .addValue("d", (long) contenuto.length)
                        .addValue("c", contenuto));
        return elencoDi(emailId);
    }

    public File scarica(long automazioneId, long emailId, long allegatoId) {
        verificaEmail(automazioneId, emailId);
        List<File> r = jdbc.query("SELECT nome_file, content_type, contenuto FROM mailing_automazioni_email_allegati "
                        + "WHERE id = :id AND email_id = :e",
                Map.of("id", allegatoId, "e", emailId),
                (rs, i) -> new File(rs.getString("nome_file"), rs.getString("content_type"), rs.getBytes("contenuto")));
        if (r.isEmpty()) {
            throw new IllegalArgumentException("Allegato non trovato");
        }
        return r.get(0);
    }

    @Transactional
    public List<MailingDto.AllegatoEmail> elimina(long automazioneId, long emailId, long allegatoId) {
        verificaEmail(automazioneId, emailId);
        jdbc.update("DELETE FROM mailing_automazioni_email_allegati WHERE id = :id AND email_id = :e",
                Map.of("id", allegatoId, "e", emailId));
        return elencoDi(emailId);
    }

    /** Gli allegati da mettere nel messaggio; nessuno se l'id è nullo (campagne, prove di template). */
    public List<File> perInvio(Long emailId) {
        if (emailId == null) {
            return List.of();
        }
        return jdbc.query("SELECT nome_file, content_type, contenuto FROM mailing_automazioni_email_allegati "
                        + "WHERE email_id = :e ORDER BY id",
                Map.of("e", emailId),
                (rs, i) -> new File(rs.getString("nome_file"), rs.getString("content_type"), rs.getBytes("contenuto")));
    }

    private void verificaEmail(long automazioneId, long emailId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM mailing_automazioni_email WHERE id = :e AND automazione_id = :a",
                Map.of("e", emailId, "a", automazioneId), Integer.class);
        if (n == null || n == 0) {
            throw new IllegalArgumentException("Email dell'automazione non trovata");
        }
    }

    /** Solo il nome, senza percorso e caratteri di controllo; mai vuoto. */
    static String nomeFile(String originale) {
        String n = originale == null ? "" : originale.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").trim();
        if (n.length() > 200) {
            int punto = n.lastIndexOf('.');
            String est = punto > 0 && n.length() - punto <= 10 ? n.substring(punto) : "";
            n = n.substring(0, 200 - est.length()) + est;
        }
        return StringUtils.hasText(n) ? n : "allegato";
    }

    static String tipo(String contentType) {
        if (!StringUtils.hasText(contentType) || contentType.length() > 150 || !contentType.contains("/")) {
            return "application/octet-stream";
        }
        return contentType.trim();
    }
}
