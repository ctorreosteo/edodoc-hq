package it.edodoc.hq.services;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigAdminServiceTest {

    @Test
    void riconosceIlTipoDalValore() {
        assertThat(ConfigAdminService.tipo("true")).isEqualTo("BOOLEANO");
        assertThat(ConfigAdminService.tipo("1500.00")).isEqualTo("NUMERO");
        assertThat(ConfigAdminService.tipo("{\"a\": 1}")).isEqualTo("JSON");
        assertThat(ConfigAdminService.tipo("Gentile {nome},\nti scrivo")).isEqualTo("TESTO_LUNGO");
        assertThat(ConfigAdminService.tipo("lun-ven 09:00-19:30")).isEqualTo("TESTO");
    }

    @Test
    void iSegretiNonEsconoInChiaro() {
        assertThat(ConfigSegrete.isSegreta("YOUTUBE_OAUTH_REFRESH_TOKEN")).isTrue();
        assertThat(ConfigSegrete.isSegreta("ACCETTAZIONE_SIGILLO_P12")).isTrue();
        assertThat(ConfigSegrete.isSegreta("ACCETTAZIONE_SIGILLO_P12_PASSWORD")).isTrue();
        assertThat(ConfigSegrete.isSegreta("EMAIL_RESET_PASSWORD")).isFalse();
        assertThat(ConfigSegrete.isSegreta("CONOSCITIVA_ORARI")).isFalse();
    }
}
