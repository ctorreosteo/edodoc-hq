package it.edodoc.hq.services;

import it.edodoc.hq.models.EbookRichiesta;
import it.edodoc.hq.repositories.EbookRichiestaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Email che porta l'ebook: HTML impaginato con l'immagine dei dispositivi incorporata e il PDF in allegato, spedita
 * dall'account Google del gestionale. Parte subito dopo il salvataggio della richiesta; se Gmail è spento o non
 * risponde, la richiesta resta da spedire e la riprende {@link it.edodoc.hq.jobs.EbookJob}.
 */
@Service
public class EbookEmailService {

    private static final Logger logger = LoggerFactory.getLogger(EbookEmailService.class);

    static final String NOME_PDF = "togli-la-pancia-senza-rinunce.pdf";
    static final String OGGETTO_PREDEFINITO = "Il tuo ebook è arrivato: Togli la pancia senza rinunce";
    static final String MITTENTE_PREDEFINITO = "Dott. Edoardo Bo";
    /** Oltre questo tempo una richiesta ferma in IN_INVIO è di un'istanza caduta a metà: si può riprendere. */
    public static final int MINUTI_BLOCCO = 15;

    private final EbookRichiestaRepository repository;
    private final GmailService gmailService;
    private final ConfigService configService;
    private final TransactionTemplate transazione;

    private volatile Contenuti contenuti;

    record Contenuti(String modello, byte[] immagine, byte[] pdf) {
    }

    public EbookEmailService(EbookRichiestaRepository repository, GmailService gmailService,
                             ConfigService configService, PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.gmailService = gmailService;
        this.configService = configService;
        this.transazione = new TransactionTemplate(transactionManager);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void dopoSalvataggio(EbookService.RichiestaSalvata evento) {
        invia(evento.id());
    }

    /** Spedisce l'ebook se la richiesta è ancora da spedire e Gmail è acceso. Non lancia mai: l'esito resta sulla riga. */
    public void invia(long richiestaId) {
        if (!gmailService.isAttivo()) {
            logger.info("Ebook {} non inviato per ora: l'invio da Gmail è spento, lo riprende il job", richiestaId);
            return;
        }
        LocalDateTime adesso = LocalDateTime.now();
        Integer preso = transazione.execute(s -> repository.prendiInCarico(richiestaId, adesso, adesso.minusMinutes(MINUTI_BLOCCO)));
        if (preso == null || preso == 0) {
            return;
        }
        EbookRichiesta r = repository.findById(richiestaId).orElse(null);
        if (r == null) {
            return;
        }
        try {
            Contenuti c = contenuti();
            String oggetto = testoConfig("EBOOK_EMAIL_OGGETTO", OGGETTO_PREDEFINITO);
            String mittente = testoConfig("EMITTENTE_NOME", MITTENTE_PREDEFINITO);
            gmailService.inviaImpaginata(mittente, r.getEmail(), oggetto, testo(r.getNome()), html(c.modello(), r.getNome()),
                    new GmailService.ImmagineInline("dispositivi", "image/jpeg", c.immagine()), NOME_PDF, c.pdf());
            esito(richiestaId, EbookRichiesta.Stato.INVIATA, null);
            logger.info("Ebook {} inviato", richiestaId);
        } catch (RuntimeException e) {
            logger.warn("Ebook {} non inviato: {}", richiestaId, e.getMessage());
            esito(richiestaId, EbookRichiesta.Stato.ERRORE, e.getMessage());
        }
    }

    private void esito(long richiestaId, EbookRichiesta.Stato stato, String errore) {
        transazione.executeWithoutResult(s -> repository.findById(richiestaId).ifPresent(r -> {
            r.setStato(stato);
            r.setUltimoErrore(errore == null ? null : errore.length() > 500 ? errore.substring(0, 500) : errore);
            if (stato == EbookRichiesta.Stato.INVIATA) {
                r.setInviataIl(LocalDateTime.now());
            }
            repository.save(r);
        }));
    }

    private String testoConfig(String chiave, String predefinito) {
        String valore = configService.get(chiave);
        return valore == null || valore.isBlank() ? predefinito : valore.replaceAll("[\\r\\n]+", " ").trim();
    }

    static String html(String modello, String nome) {
        return modello.replace("{{nome}}", HtmlUtils.htmlEscape(nome == null || nome.isBlank() ? "ciao" : nome));
    }

    /** Versione senza HTML, per i client che non la mostrano e per i filtri antispam. */
    static String testo(String nome) {
        return "Ciao " + (nome == null || nome.isBlank() ? "" : nome) + ",\n\n"
                + "eccolo: in allegato trovi \"Togli la pancia senza rinunce\", il mio ebook sulla dieta flessibile "
                + "animal-based. Puoi leggerlo sul telefono, sul tablet o sul computer.\n\n"
                + "Da dove partire:\n"
                + "1. A ogni pasto chiediti: \"dov'è la proteina?\". Per ora basta guardare.\n"
                + "2. Scegli una sola abitudine, la più semplice, e ripetila per due settimane.\n"
                + "3. Se hai tempo per un solo capitolo, leggi l'8: è la parte che decide il risultato.\n\n"
                + "Buona lettura,\nEdoardo\n\n"
                + "Non vedi l'allegato? Cerca il file " + NOME_PDF + " in fondo a questa email.\n"
                + "Se vuoi farti accompagnare in un percorso individuale: https://www.edodoc.it/consulenza-conoscitiva\n\n"
                + "Ricevi questa email perché hai chiesto l'ebook gratuito su edodoc.it.";
    }

    /** PDF, immagine e modello si leggono una volta sola: stanno nel jar e non cambiano finché non si ripubblica. */
    Contenuti contenuti() {
        Contenuti c = contenuti;
        if (c == null) {
            c = carica();
            contenuti = c;
        }
        return c;
    }

    static Contenuti carica() {
        return new Contenuti(new String(leggi("ebook/email.html"), StandardCharsets.UTF_8),
                leggi("ebook/dispositivi.jpg"), leggi("ebook/" + NOME_PDF));
    }

    private static byte[] leggi(String percorso) {
        try (InputStream in = new ClassPathResource(percorso).getInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Risorsa dell'ebook mancante: " + percorso, e);
        }
    }
}
