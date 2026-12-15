package it.edodoc.hq.controllers;

import it.edodoc.hq.dto.ApiResponseDto;
import it.edodoc.hq.dto.ConfigAdminDto;
import it.edodoc.hq.services.ConfigAdminService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Pagina Configurazione: le variabili della tabella {@code config} (solo ADMIN, come tutto il gestionale). */
@RestController
@RequestMapping("/api/admin/config")
public class ConfigAdminController {

    private final ConfigAdminService configAdminService;

    public ConfigAdminController(ConfigAdminService configAdminService) {
        this.configAdminService = configAdminService;
    }

    @GetMapping
    public ApiResponseDto<List<ConfigAdminDto>> elenco() {
        return ApiResponseDto.success(configAdminService.elenco());
    }

    @PutMapping("/{chiave}")
    public ApiResponseDto<ConfigAdminDto> aggiorna(@PathVariable String chiave, @RequestBody ConfigAdminDto.Aggiorna body,
                                                   Authentication authentication) {
        return ApiResponseDto.success("Variabile aggiornata", configAdminService.aggiorna(chiave,
                body != null ? body.valore() : null, authentication != null ? authentication.getName() : "-"));
    }
}
