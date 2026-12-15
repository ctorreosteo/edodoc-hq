package it.edodoc.hq.services;

import jakarta.mail.BodyPart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class EbookEmailServiceTest {

    @Test
    void risorseDellEbook_stannoNelJar() {
        EbookEmailService.Contenuti c = EbookEmailService.carica();
        assertThat(new String(Arrays.copyOf(c.pdf(), 5), StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(c.pdf().length).isGreaterThan(1_000_000);
        assertThat(c.immagine()[0] & 0xFF).isEqualTo(0xFF);
        assertThat(c.immagine()[1] & 0xFF).isEqualTo(0xD8);
        assertThat(c.modello()).contains("{{nome}}").contains("cid:dispositivi");
    }

    @Test
    void nomeNelModello_eEscapato() {
        assertThat(EbookEmailService.html("<p>Ciao {{nome}},</p>", "Anna <script>"))
                .isEqualTo("<p>Ciao Anna &lt;script&gt;,</p>");
        assertThat(EbookEmailService.testo("Anna")).startsWith("Ciao Anna,").contains(EbookEmailService.NOME_PDF);
    }

    @Test
    void emailImpaginata_haImmagineNelCorpoEPdfInAllegato() throws Exception {
        byte[] grezzo = GmailService.mimeImpaginato("supporto@edodoc.it", "Dott. Edoardo Bo", "anna@esempio.it",
                "Il tuo ebook è arrivato", "Ciao Anna", "<img src=\"cid:dispositivi\">",
                new GmailService.ImmagineInline("dispositivi", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, 1}),
                "togli-la-pancia-senza-rinunce.pdf", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));
        MimeMessage m = new MimeMessage(Session.getInstance(new Properties()), new ByteArrayInputStream(grezzo));

        InternetAddress da = (InternetAddress) m.getFrom()[0];
        assertThat(da.getAddress()).isEqualTo("supporto@edodoc.it");
        assertThat(da.getPersonal()).isEqualTo("Dott. Edoardo Bo");
        assertThat(m.getSubject()).isEqualTo("Il tuo ebook è arrivato");

        MimeMultipart mixed = (MimeMultipart) m.getContent();
        assertThat(mixed.getContentType()).startsWith("multipart/mixed");
        assertThat(mixed.getCount()).isEqualTo(2);

        MimeMultipart related = (MimeMultipart) mixed.getBodyPart(0).getContent();
        assertThat(related.getContentType()).startsWith("multipart/related");
        MimeMultipart alternative = (MimeMultipart) related.getBodyPart(0).getContent();
        assertThat(alternative.getContentType()).startsWith("multipart/alternative");
        assertThat(alternative.getBodyPart(1).getContentType()).startsWith("text/html");
        BodyPart immagine = related.getBodyPart(1);
        assertThat(immagine.getHeader("Content-ID")[0]).isEqualTo("<dispositivi>");
        assertThat(immagine.getDisposition()).isEqualTo(Part.INLINE);

        BodyPart pdf = mixed.getBodyPart(1);
        assertThat(pdf.getContentType()).startsWith("application/pdf");
        assertThat(pdf.getDisposition()).isEqualTo(Part.ATTACHMENT);
        assertThat(pdf.getFileName()).isEqualTo("togli-la-pancia-senza-rinunce.pdf");
    }

    @Test
    void nomeDellaRichiesta_pulitoSenzaStravolgerlo() {
        assertThat(EbookService.nome("  anna   maria ")).isEqualTo("Anna maria");
        assertThat(EbookService.nome("Luca")).isEqualTo("Luca");
        assertThat(EbookService.nome("McDonald")).isEqualTo("McDonald");
    }
}
