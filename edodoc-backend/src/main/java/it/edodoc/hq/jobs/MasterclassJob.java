package it.edodoc.hq.jobs;

import it.edodoc.hq.repositories.MasterclassRichiestaRepository;
import it.edodoc.hq.services.MasterclassEmailService;
import it.edodoc.hq.services.GmailService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Riprende le masterclass rimaste senza email: Gmail spento al momento della richiesta, Google che non rispondeva,
 * un'istanza caduta a metà. Riprova ogni 10 minuti, al massimo 5 volte, solo per le richieste delle ultime 48 ore:
 * dopo, il link arriverebbe quando la persona se n'è già dimenticata.
 */
@Component
public class MasterclassJob {

    static final int ORE_VALIDITA = 48;
    static final int MAX_TENTATIVI = 5;

    private final MasterclassRichiestaRepository repository;
    private final MasterclassEmailService emailService;
    private final GmailService gmailService;
    private final ScheduledJobClusterLock clusterLock;

    public MasterclassJob(MasterclassRichiestaRepository repository, MasterclassEmailService emailService, GmailService gmailService,
                    ScheduledJobClusterLock clusterLock) {
        this.repository = repository;
        this.emailService = emailService;
        this.gmailService = gmailService;
        this.clusterLock = clusterLock;
    }

    // Spento: l'email provvisoria non parte più, la consegna è passata all'automazione dell'Email Marketing.
    public void riprova() {
        if (!gmailService.isAttivo()) {
            return;
        }
        clusterLock.runIfAcquired(ScheduledJobClusterLock.name("MasterclassRiprova"), () -> {
            LocalDateTime adesso = LocalDateTime.now();
            // Le richieste degli ultimi 2 minuti le sta già spedendo il thread nato con loro
            for (Long id : repository.daRiprovare(adesso.minusHours(ORE_VALIDITA), adesso.minusMinutes(2), MAX_TENTATIVI,
                    adesso.minusMinutes(MasterclassEmailService.MINUTI_BLOCCO))) {
                emailService.invia(id);
            }
        });
    }
}
