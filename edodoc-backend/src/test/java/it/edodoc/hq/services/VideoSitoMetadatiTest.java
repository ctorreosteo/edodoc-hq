package it.edodoc.hq.services;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VideoSitoMetadatiTest {

    @Test
    void iVideoDelSitoSonoPubbliciQuelliDeiCorsiFirmati() {
        assertThat(CloudflareStreamService.metadati("Lezione 1", true)).contains(",requiresignedurls");
        assertThat(CloudflareStreamService.metadati("Sito: Angelo", false)).doesNotContain("requiresignedurls").contains(",name ");
    }
}
