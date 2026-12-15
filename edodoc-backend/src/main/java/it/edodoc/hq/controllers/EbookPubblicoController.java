package it.edodoc.hq.controllers;

import it.edodoc.hq.dto.ApiResponseDto;
import it.edodoc.hq.dto.EbookDto;
import it.edodoc.hq.services.EbookService;
import it.edodoc.hq.services.MailingRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API pubblica del sito, senza login: richiesta dell'ebook gratuito dalla pagina /libro. Limitata per IP. */
@RestController
@RequestMapping("/api/pubblico/ebook")
public class EbookPubblicoController {

    static final int MAX_RICHIESTE_MINUTO = 5;

    private final EbookService ebookService;
    private final MailingRateLimiter limiter;

    public EbookPubblicoController(EbookService ebookService, MailingRateLimiter limiter) {
        this.ebookService = ebookService;
        this.limiter = limiter;
    }

    @PostMapping
    public ResponseEntity<ApiResponseDto<Void>> richiedi(@Valid @RequestBody EbookDto.Richiesta richiesta,
                                                         HttpServletRequest request) {
        String ip = MailingPubblicoController.ip(request);
        if (!limiter.consenti("ebook", ip, MAX_RICHIESTE_MINUTO)) {
            String m = "Troppi tentativi in poco tempo. Riprova tra qualche minuto.";
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(ApiResponseDto.error(m, m));
        }
        ebookService.richiedi(richiesta, ip);
        return ResponseEntity.ok(ApiResponseDto.success("Ebook in arrivo", null));
    }
}
