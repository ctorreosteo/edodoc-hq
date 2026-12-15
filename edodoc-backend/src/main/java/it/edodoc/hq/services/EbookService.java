package it.edodoc.hq.services;

import it.edodoc.hq.dto.EbookDto;
import it.edodoc.hq.models.EbookRichiesta;
import it.edodoc.hq.repositories.EbookRichiestaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * Ebook gratuito chiesto dal sito: salva la richiesta e crea il contatto dell'Email Marketing
 * ({@link MailingEventiGestionaleService}). L'email con il PDF la manda l'automazione "Dal libro alla videochiamata";
 * {@link EbookEmailService} (la vecchia email provvisoria) non parte più.
 * La risposta al sito è sempre la stessa, così il modulo non rivela se un'email era già passata di qui.
 */
@Service
public class EbookService {

    private static final Logger logger = LoggerFactory.getLogger(EbookService.class);

    /** Oltre questo numero di richieste in 24 ore la stessa email non riceve altre copie: il modulo non diventa un cannone. */
    static final int MAX_PER_EMAIL_GIORNO = 3;

    /** Pubblicato dopo il salvataggio: lo raccoglie l'invio dell'email, a transazione chiusa. */
    public record RichiestaSalvata(long id) {
    }

    private final EbookRichiestaRepository repository;
    private final ApplicationEventPublisher publisher;
    private final MailingEventiGestionaleService mailingEventi;

    public EbookService(EbookRichiestaRepository repository, ApplicationEventPublisher publisher,
                        MailingEventiGestionaleService mailingEventi) {
        this.repository = repository;
        this.publisher = publisher;
        this.mailingEventi = mailingEventi;
    }

    @Transactional
    public void richiedi(EbookDto.Richiesta r, String ip) {
        if (StringUtils.hasText(r.sito())) {
            logger.info("Ebook: richiesta scartata, campo nascosto compilato (probabile bot)");
            return;
        }
        String email = MailingCsv.normalizzaEmail(r.email());
        if (email == null) {
            throw new IllegalArgumentException("Questa email non sembra valida");
        }
        if (repository.contaPerEmailDal(email, LocalDateTime.now().minusDays(1)) >= MAX_PER_EMAIL_GIORNO) {
            logger.info("Ebook: troppe richieste nelle ultime 24 ore per la stessa email, nessun nuovo invio");
            return;
        }
        EbookRichiesta richiesta = new EbookRichiesta();
        richiesta.setNome(nome(r.nome()));
        richiesta.setEmail(email);
        richiesta.setIp(ip != null && ip.length() <= 45 ? ip : null);
        richiesta = repository.save(richiesta);
        // Niente più email provvisoria dal codice: la consegna la fa l'automazione dell'Email Marketing
        // ("Dal libro alla videochiamata"), che parte da mailingEventi qui sotto. Così arriva una sola email.
        mailingEventi.ebookRichiesto(richiesta.getId());
    }

    /** Spazi in eccesso via, iniziale maiuscola se è stato scritto tutto minuscolo. */
    static String nome(String grezzo) {
        String n = grezzo == null ? "" : grezzo.trim().replaceAll("\\s+", " ");
        if (n.length() > 80) {
            n = n.substring(0, 80).trim();
        }
        if (!n.isEmpty() && n.equals(n.toLowerCase())) {
            n = Character.toUpperCase(n.charAt(0)) + n.substring(1);
        }
        return n;
    }
}
