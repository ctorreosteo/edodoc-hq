package it.edodoc.hq.services;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MasterclassEmailServiceTest {

    @Test
    void lEmailPortaIlLinkAllaLezioneEIlNome() {
        String html = MasterclassEmailService.html(MasterclassEmailService.carica(), "Giulia <b>", "https://youtu.be/ybBpfqllnz4");
        assertThat(html)
                .contains("Ciao Giulia &lt;b&gt;,")
                .contains("href=\"https://youtu.be/ybBpfqllnz4\"")
                .doesNotContain("{{nome}}")
                .doesNotContain("{{link}}");
        assertThat(MasterclassEmailService.testo("Giulia", "https://youtu.be/ybBpfqllnz4"))
                .startsWith("Ciao Giulia,")
                .contains("Guarda la lezione: https://youtu.be/ybBpfqllnz4");
    }
}
