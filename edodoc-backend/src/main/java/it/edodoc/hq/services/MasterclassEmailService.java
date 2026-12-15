package it.edodoc.hq.services;

import it.edodoc.hq.models.MasterclassRichiesta;
import it.edodoc.hq.repositories.MasterclassRichiestaRepository;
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
 * Email che porta il link alla masterclass, impaginata e spedita dall'account Google del gestionale. Il link sta in
 * MASTERCLASS_VIDEO_URL: cambiando video basta aggiornarlo dalla Configurazione. Parte subito dopo il salvataggio della
 * richiesta; se Gmail è spento o non risponde, la richiesta resta da spedire e la riprende
 * {@link it.edodoc.hq.jobs.MasterclassJob}.
 */
@Service
public class MasterclassEmailService {

    private static final Logger logger = LoggerFactory.getLogger(MasterclassEmailService.class);

    static final String LINK_PREDEFINITO = "https://youtu.be/ybBpfqllnz4";
    static final String OGGETTO_PREDEFINITO = "La tua masterclass gratuita: perché riprendi sempre il peso";
    static final String MITTENTE_PREDEFINITO = "Dott. Edoardo Bo";
    /** Oltre questo tempo una richiesta ferma in IN_INVIO è di un'istanza caduta a metà: si può riprendere. */
    public static final int MINUTI_BLOCCO = 15;

    private final MasterclassRichiestaRepository repository;
    private final GmailService gmailService;
    private final ConfigService configService;
    private final TransactionTemplate transazione;
    private volatile String modello;

    public MasterclassEmailService(MasterclassRichiestaRepository repository, GmailService gmailService,
                                   ConfigService configService, PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.gmailService = gmailService;
        this.configService = configService;
        this.transazione = new TransactionTemplate(transactionManager);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void dopoSalvataggio(MasterclassService.RichiestaSalvata evento) {
        invia(evento.id());
    }

    /** Spedisce il link se la richiesta è ancora da spedire e Gmail è acceso. Non lancia mai: l'esito resta sulla riga. */
    public void invia(long richiestaId) {
        if (!gmailService.isAttivo()) {
            logger.info("Masterclass {} non inviata per ora: l'invio da Gmail è spento, la riprende il job", richiestaId);
            return;
        }
        LocalDateTime adesso = LocalDateTime.now();
        Integer preso = transazione.execute(s -> repository.prendiInCarico(richiestaId, adesso, adesso.minusMinutes(MINUTI_BLOCCO)));
        if (preso == null || preso == 0) {
            return;
        }
        MasterclassRichiesta r = repository.findById(richiestaId).orElse(null);
        if (r == null) {
            return;
        }
        try {
            String link = testoConfig("MASTERCLASS_VIDEO_URL", LINK_PREDEFINITO);
            String oggetto = testoConfig("MASTERCLASS_EMAIL_OGGETTO", OGGETTO_PREDEFINITO);
            String mittente = testoConfig("EMITTENTE_NOME", MITTENTE_PREDEFINITO);
            gmailService.inviaImpaginata(mittente, r.getEmail(), oggetto, testo(r.getNome(), link), html(modello(), r.getNome(), link),
                    null, null, null);
            esito(richiestaId, MasterclassRichiesta.Stato.INVIATA, null);
            logger.info("Masterclass {} inviata", richiestaId);
        } catch (RuntimeException e) {
            logger.warn("Masterclass {} non inviata: {}", richiestaId, e.getMessage());
            esito(richiestaId, MasterclassRichiesta.Stato.ERRORE, e.getMessage());
        }
    }

    private void esito(long richiestaId, MasterclassRichiesta.Stato stato, String errore) {
        transazione.executeWithoutResult(s -> repository.findById(richiestaId).ifPresent(r -> {
            r.setStato(stato);
            r.setUltimoErrore(errore == null ? null : errore.length() > 500 ? errore.substring(0, 500) : errore);
            if (stato == MasterclassRichiesta.Stato.INVIATA) {
                r.setInviataIl(LocalDateTime.now());
            }
            repository.save(r);
        }));
    }

    private String testoConfig(String chiave, String predefinito) {
        String valore = configService.get(chiave);
        return valore == null || valore.isBlank() ? predefinito : valore.replaceAll("[\\r\\n]+", " ").trim();
    }

    static String html(String modello, String nome, String link) {
        return modello.replace("{{nome}}", HtmlUtils.htmlEscape(nome == null || nome.isBlank() ? "ciao" : nome))
                .replace("{{link}}", HtmlUtils.htmlEscape(link));
    }

    /** Versione senza HTML, per i client che non la mostrano e per i filtri antispam. */
    static String testo(String nome, String link) {
        return "Ciao " + (nome == null || nome.isBlank() ? "" : nome) + ",\n\n"
                + "eccola: la lezione che mi hai chiesto. Non hai fallito tu, ha fallito la dieta. Qui capisci cosa è "
                + "successo davvero le altre volte, così smetti di darti la colpa e sai cosa cambiare prima di ripartire.\n\n"
                + "Guarda la lezione: " + link + "\n\n"
                + "Nella lezione scopri:\n"
                + "- perché il corpo si difende da ogni dieta restrittiva, e perché non è colpa tua;\n"
                + "- i 3 loop che ti riportano sempre al punto di partenza, e come riconoscerli prima che scattino di nuovo;\n"
                + "- cosa deve cambiare davvero, per non ricominciare da capo.\n\n"
                + "Dopo la lezione, se vuoi capire insieme da dove ripartire nel tuo caso, prenota una chiamata conoscitiva "
                + "gratuita: https://www.edodoc.it/prenota\n\n"
                + "Edoardo\n\n"
                + "Ricevi questa email perché hai chiesto la masterclass gratuita su edodoc.it.";
    }

    /** Il modello sta nel jar e non cambia finché non si ripubblica: si legge una volta sola. */
    String modello() {
        String m = modello;
        if (m == null) {
            m = carica();
            modello = m;
        }
        return m;
    }

    static String carica() {
        try (InputStream in = new ClassPathResource("masterclass/email.html").getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Modello dell'email della masterclass mancante", e);
        }
    }
}
