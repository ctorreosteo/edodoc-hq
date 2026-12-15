package it.edodoc.hq.controllers;

import it.edodoc.hq.dto.ApiResponseDto;
import it.edodoc.hq.dto.MasterclassDto;
import it.edodoc.hq.services.MasterclassService;
import it.edodoc.hq.services.MailingRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API pubblica del sito, senza login: richiesta della masterclass gratuita dalla pagina /masterclass. Limitata per IP. */
@RestController
@RequestMapping("/api/pubblico/masterclass")
public class MasterclassPubblicoController {

    static final int MAX_RICHIESTE_MINUTO = 5;

    private final MasterclassService masterclassService;
    private final MailingRateLimiter limiter;

    public MasterclassPubblicoController(MasterclassService masterclassService, MailingRateLimiter limiter) {
        this.masterclassService = masterclassService;
        this.limiter = limiter;
    }

    @PostMapping
    public ResponseEntity<ApiResponseDto<Void>> richiedi(@Valid @RequestBody MasterclassDto.Richiesta richiesta,
                                                         HttpServletRequest request) {
        String ip = MailingPubblicoController.ip(request);
        if (!limiter.consenti("masterclass", ip, MAX_RICHIESTE_MINUTO)) {
            String m = "Troppi tentativi in poco tempo. Riprova tra qualche minuto.";
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(ApiResponseDto.error(m, m));
        }
        masterclassService.richiedi(richiesta, ip);
        return ResponseEntity.ok(ApiResponseDto.success("Masterclass in arrivo", null));
    }
}
