package it.edodoc.hq.services;

import it.edodoc.hq.models.MailingMittente;
import jakarta.mail.BodyPart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.internet.MimeUtility;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Il messaggio con allegati: multipart/mixed con testo e HTML davanti e il file intatto dopo, anche riletto dal MIME. */
class MailingAllegatiMimeTest {

    private static MailingMittente mittente() {
        return MailingMittente.builder().email("news@studio.it").nomeVisualizzato("Dr. Edoardo Bo").build();
    }

    @Test
    void senzaAllegatiResta_alternative() throws Exception {
        MimeMessage msg = MailingComposizioneService.costruisciMime(mittente(), "maria@esempio.it", null, "Ciao",
                "<p>Ciao</p>", "<id@studio.it>", Map.of(), List.of());
        assertTrue(msg.getContentType().startsWith("multipart/alternative"));
    }

    @Test
    void conAllegatoDiventaMixedEIlFileArrivaIntatto() throws Exception {
        byte[] pdf = "%PDF-1.4 finto contenuto àè".getBytes("UTF-8");
        MimeMessage msg = MailingComposizioneService.costruisciMime(mittente(), "maria@esempio.it", "Maria", "Il tuo libro",
                "<p>Ciao <b>Maria</b></p>", "<id@studio.it>", Map.of(),
                List.of(new MailingAllegatiService.File("Togli la pancia senza rinunce.pdf", "application/pdf", pdf)));

        // Si serializza e si rilegge, come fa chi lo riceve
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        msg.writeTo(out);
        MimeMessage letto = new MimeMessage(Session.getInstance(new Properties()), new ByteArrayInputStream(out.toByteArray()));

        assertTrue(letto.getContentType().startsWith("multipart/mixed"));
        MimeMultipart misto = (MimeMultipart) letto.getContent();
        assertEquals(2, misto.getCount());
        assertTrue(misto.getBodyPart(0).getContentType().startsWith("multipart/alternative"));
        BodyPart file = misto.getBodyPart(1);
        assertEquals(Part.ATTACHMENT, file.getDisposition());
        assertEquals("Togli la pancia senza rinunce.pdf", MimeUtility.decodeText(file.getFileName()));
        assertTrue(file.getContentType().startsWith("application/pdf"));
        assertArrayEquals(pdf, file.getInputStream().readAllBytes());
    }

    @Test
    void nomeFileRipulito() {
        assertEquals("libro.pdf", MailingAllegatiService.nomeFile("C:\\Users\\x\\libro.pdf"));
        assertEquals("allegato", MailingAllegatiService.nomeFile("  "));
        assertEquals("application/octet-stream", MailingAllegatiService.tipo(null));
    }
}
