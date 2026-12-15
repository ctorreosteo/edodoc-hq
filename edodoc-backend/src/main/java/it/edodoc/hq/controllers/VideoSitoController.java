package it.edodoc.hq.controllers;

import it.edodoc.hq.dto.ApiResponseDto;
import it.edodoc.hq.dto.VideoSitoDto;
import it.edodoc.hq.services.CloudflareStreamService;
import it.edodoc.hq.services.VideoSitoService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Video del sito edodoc.it, gestiti dal gestionale (solo admin, come tutta l'API non pubblica). */
@RestController
@RequestMapping("/api/video-sito")
public class VideoSitoController {

    private final VideoSitoService service;

    public VideoSitoController(VideoSitoService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponseDto<List<VideoSitoDto.Riga>> elenco() {
        return ApiResponseDto.success(service.elenco());
    }

    @GetMapping("/cloudflare")
    public ApiResponseDto<VideoSitoDto.Cloudflare> cloudflare() {
        return ApiResponseDto.success(service.cloudflare());
    }

    @PostMapping
    public ApiResponseDto<VideoSitoDto.Riga> crea(@Valid @RequestBody VideoSitoDto.Salva richiesta) {
        return ApiResponseDto.success("Video aggiunto", service.crea(richiesta));
    }

    @PutMapping("/{id}")
    public ApiResponseDto<VideoSitoDto.Riga> aggiorna(@PathVariable Long id, @Valid @RequestBody VideoSitoDto.Salva richiesta) {
        return ApiResponseDto.success("Video salvato", service.aggiorna(id, richiesta));
    }

    @DeleteMapping("/{id}")
    public ApiResponseDto<Void> elimina(@PathVariable Long id) {
        service.elimina(id);
        return ApiResponseDto.success("Video tolto dal sito", null);
    }

    @PostMapping("/upload")
    public ApiResponseDto<VideoSitoDto.Upload> avviaUpload(@Valid @RequestBody VideoSitoDto.AvviaUpload richiesta) {
        return ApiResponseDto.success(service.avviaUpload(richiesta));
    }

    @GetMapping("/cloudflare/{cloudflareId}")
    public ApiResponseDto<CloudflareStreamService.InfoVideo> stato(@PathVariable String cloudflareId) {
        return ApiResponseDto.success(service.stato(cloudflareId));
    }
}
