package it.edodoc.hq.services;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.edodoc.hq.dto.ConfigAdminDto;
import it.edodoc.hq.exception.RisorsaNonTrovataException;
import it.edodoc.hq.models.Config;
import it.edodoc.hq.repositories.ConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Pagina Configurazione: tutte le variabili della tabella {@code config}, da leggere e cambiare.
 * Le chiavi non si creano né si eliminano da qui (nascono con le migrazioni); la descrizione è di sola lettura.
 * I segreti non escono in chiaro; i valori scritti dal sistema si leggono e basta.
 */
@Service
public class ConfigAdminService {

    private static final Logger logger = LoggerFactory.getLogger(ConfigAdminService.class);
    private static final Pattern NUMERO = Pattern.compile("^-?\\d+([.,]\\d+)?$");
    private static final int SOGLIA_TESTO_LUNGO = 120;
    private static final ObjectMapper JSON = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private final ConfigRepository configRepository;

    public ConfigAdminService(ConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    @Transactional(readOnly = true)
    public List<ConfigAdminDto> elenco() {
        return configRepository.findAll().stream()
                .sorted(Comparator.comparing(c -> c.getChiave().toUpperCase(Locale.ROOT)))
                .map(ConfigAdminService::dto)
                .toList();
    }

    /**
     * Sostituisce il valore così com'è (testi lunghi e JSON compresi). Un interruttore accetta solo TRUE o FALSE,
     * un JSON valido resta un JSON valido.
     */
    @Transactional
    public ConfigAdminDto aggiorna(String chiave, String nuovoValore, String autore) {
        Config config = configRepository.findByChiave(chiave)
                .orElseThrow(() -> new RisorsaNonTrovataException("Variabile " + chiave + " inesistente"));
        if (ConfigService.isDiSistema(chiave)) {
            throw new IllegalArgumentException("Questo valore lo scrive il sistema: non si cambia a mano");
        }
        String valore = nuovoValore == null ? "" : nuovoValore;
        String tipo = tipo(config.getValore());
        if ("BOOLEANO".equals(tipo) && !valore.isBlank() && !isBooleano(valore)) {
            throw new IllegalArgumentException("Valore non valido: questa variabile accetta solo TRUE o FALSE");
        }
        if ("JSON".equals(tipo) && !valore.isBlank() && !isJson(valore)) {
            throw new IllegalArgumentException("JSON non valido: controlla parentesi, virgole e virgolette prima di salvare");
        }
        config.setValore(valore);
        logger.info("[CONFIGURAZIONE] {} ha modificato {} ({} caratteri)", autore, chiave, valore.length());
        return dto(config);
    }

    private static ConfigAdminDto dto(Config c) {
        String valore = c.getValore() == null ? "" : c.getValore();
        boolean segreta = ConfigSegrete.isSegreta(c.getChiave());
        return new ConfigAdminDto(c.getId(), c.getChiave(), segreta ? null : valore, c.getDescrizione(), segreta,
                !valore.isBlank(), valore.length(), segreta ? "TESTO" : tipo(valore), ConfigService.isDiSistema(c.getChiave()));
    }

    static String tipo(String valore) {
        String v = valore == null ? "" : valore.trim();
        if (isBooleano(v)) {
            return "BOOLEANO";
        }
        if (NUMERO.matcher(v).matches()) {
            return "NUMERO";
        }
        if ((v.startsWith("{") || v.startsWith("[")) && isJson(v)) {
            return "JSON";
        }
        if (v.length() > SOGLIA_TESTO_LUNGO || v.contains("\n")) {
            return "TESTO_LUNGO";
        }
        return "TESTO";
    }

    private static boolean isBooleano(String v) {
        String t = v.trim();
        return "true".equalsIgnoreCase(t) || "false".equalsIgnoreCase(t);
    }

    private static boolean isJson(String v) {
        try {
            JSON.readTree(v);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
