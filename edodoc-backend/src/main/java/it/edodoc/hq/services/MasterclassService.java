package it.edodoc.hq.services;

import it.edodoc.hq.dto.MasterclassDto;
import it.edodoc.hq.models.MasterclassRichiesta;
import it.edodoc.hq.repositories.MasterclassRichiestaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * Masterclass gratuita chiesta dal sito: salva la richiesta e crea il contatto dell'Email Marketing
 * ({@link MailingEventiGestionaleService}). L'email con la lezione la manda l'automazione "Consegna masterclass";
 * {@link MasterclassEmailService} (la vecchia email provvisoria) non parte più.
 * La risposta al sito è sempre la stessa, così il modulo non rivela se un'email era già passata di qui.
 */
@Service
public class MasterclassService {

    private static final Logger logger = LoggerFactory.getLogger(MasterclassService.class);

    /** Oltre questo numero di richieste in 24 ore la stessa email non riceve altre copie. */
    static final int MAX_PER_EMAIL_GIORNO = 3;

    /** Pubblicato dopo il salvataggio: lo raccoglie l'invio dell'email, a transazione chiusa. */
    public record RichiestaSalvata(long id) {
    }

    private final MasterclassRichiestaRepository repository;
    private final ApplicationEventPublisher publisher;
    private final MailingEventiGestionaleService mailingEventi;

    public MasterclassService(MasterclassRichiestaRepository repository, ApplicationEventPublisher publisher,
                              MailingEventiGestionaleService mailingEventi) {
        this.repository = repository;
        this.publisher = publisher;
        this.mailingEventi = mailingEventi;
    }

    @Transactional
    public void richiedi(MasterclassDto.Richiesta r, String ip) {
        if (StringUtils.hasText(r.sito())) {
            logger.info("Masterclass: richiesta scartata, campo nascosto compilato (probabile bot)");
            return;
        }
        String email = MailingCsv.normalizzaEmail(r.email());
        if (email == null) {
            throw new IllegalArgumentException("Questa email non sembra valida");
        }
        if (repository.contaPerEmailDal(email, LocalDateTime.now().minusDays(1)) >= MAX_PER_EMAIL_GIORNO) {
            logger.info("Masterclass: troppe richieste nelle ultime 24 ore per la stessa email, nessun nuovo invio");
            return;
        }
        MasterclassRichiesta richiesta = new MasterclassRichiesta();
        richiesta.setNome(EbookService.nome(r.nome()));
        String cognome = EbookService.nome(r.cognome());
        richiesta.setCognome(cognome.isEmpty() ? null : cognome);
        richiesta.setEmail(email);
        richiesta.setIp(ip != null && ip.length() <= 45 ? ip : null);
        richiesta = repository.save(richiesta);
        // Niente più email provvisoria dal codice: la consegna la fa l'automazione dell'Email Marketing
        // ("Consegna masterclass"), che parte da mailingEventi qui sotto. Così arriva una sola email.
        mailingEventi.masterclassRichiesta(richiesta.getId());
    }
}
