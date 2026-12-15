package it.edodoc.hq.controllers;

import it.edodoc.hq.dto.ApiResponseDto;
import it.edodoc.hq.dto.VideoSitoDto;
import it.edodoc.hq.services.VideoSitoService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Il sito legge da qui quale video mostrare per ogni caso: solo i video attivi, senza login. */
@RestController
@RequestMapping("/api/pubblico/video-sito")
public class VideoSitoPubblicoController {

    private final VideoSitoService service;

    public VideoSitoPubblicoController(VideoSitoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponseDto<List<VideoSitoDto.Pubblico>>> elenco() {
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePublic())
                .body(ApiResponseDto.success(service.pubblici()));
    }
}
