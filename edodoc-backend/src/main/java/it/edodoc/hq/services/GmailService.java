package it.edodoc.hq.services;

import com.google.api.client.http.ByteArrayContent;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.Message;
import it.edodoc.hq.exception.IntegrazioneDisattivataException;
import jakarta.activation.DataHandler;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Properties;

/** Invio dall'account Google del dottore, così le email restano nella sua posta inviata. */
@Service
public class GmailService {

    private static final Logger logger = LoggerFactory.getLogger(GmailService.class);
    private static final int SOGLIA_CARICAMENTO = 4 * 1024 * 1024;

    private final GoogleClients googleClients;
    private final ConfigService configService;

    public GmailService(GoogleClients googleClients, ConfigService configService) {
        this.googleClients = googleClients;
        this.configService = configService;
    }

    public boolean isAttivo() {
        return configService.isAttivo(ConfigService.GMAIL_ENABLED) && googleClients.isConfigurato();
    }

    public String mittente() {
        return googleClients.account();
    }

    public void invia(String destinatario, String oggetto, CorpoEmail corpo, String nomeAllegato, byte[] allegato) {
        if (!isAttivo()) {
            throw new IntegrazioneDisattivataException("L'invio email non è ancora attivo: collega l'account Google in Impostazioni");
        }
        try {
            spedisci(mime(googleClients.account(), destinatario, oggetto, corpo, nomeAllegato, allegato));
        } catch (IOException | GeneralSecurityException | MessagingException e) {
            logger.warn("Invio email fallito: {}", e.getMessage());
            throw new IllegalStateException("Google non ha accettato l'email: riprova più tardi", e);
        }
    }

    /** Immagine del corpo HTML, richiamata con {@code src="cid:<id>"}: viaggia dentro l'email, non va ospitata altrove. */
    public record ImmagineInline(String id, String mimeType, byte[] contenuto) {
    }

    /**
     * Email impaginata (HTML con un'immagine incorporata) e un PDF allegato, con il nome del mittente accanto
     * all'indirizzo. Come {@link #invia}, ma per le email automatiche che non passano dal popup.
     */
    public void inviaImpaginata(String nomeMittente, String destinatario, String oggetto, String testo, String html,
                                ImmagineInline immagine, String nomeAllegato, byte[] allegato) {
        if (!isAttivo()) {
            throw new IntegrazioneDisattivataException("L'invio email non è ancora attivo: collega l'account Google in Impostazioni");
        }
        try {
            spedisci(mimeImpaginato(googleClients.account(), nomeMittente, destinatario, oggetto, testo, html,
                    immagine, nomeAllegato, allegato));
        } catch (IOException | GeneralSecurityException | MessagingException e) {
            logger.warn("Invio email impaginata fallito: {}", e.getMessage());
            throw new IllegalStateException("Google non ha accettato l'email: riprova più tardi", e);
        }
    }

    /**
     * Fino a qualche MB il messaggio viaggia nel corpo JSON (raw); oltre, Google lo vuole come caricamento: con un
     * PDF di 6 MB, che in base64 ne pesa 8, la richiesta normale verrebbe rifiutata come troppo grande.
     */
    private void spedisci(byte[] grezzo) throws IOException, GeneralSecurityException {
        Gmail.Users.Messages messaggi = googleClients.gmail().users().messages();
        if (grezzo.length <= SOGLIA_CARICAMENTO) {
            messaggi.send("me", new Message().setRaw(Base64.getUrlEncoder().encodeToString(grezzo))).execute();
            return;
        }
        Gmail.Users.Messages.Send invio = messaggi.send("me", new Message(), new ByteArrayContent("message/rfc822", grezzo));
        invio.getMediaHttpUploader().setDirectUploadEnabled(true);
        invio.execute();
    }

    /** mixed[ related[ alternative[testo, html], immagine ], pdf ]: l'immagine nel corpo, il PDF tra gli allegati. */
    static byte[] mimeImpaginato(String mittente, String nomeMittente, String destinatario, String oggetto, String testo,
                                 String html, ImmagineInline immagine, String nomeAllegato, byte[] allegato)
            throws MessagingException, IOException {
        MimeMessage messaggio = new MimeMessage(Session.getInstance(new Properties()));
        messaggio.setFrom(nomeMittente == null || nomeMittente.isBlank()
                ? new InternetAddress(mittente)
                : new InternetAddress(mittente, nomeMittente.trim(), StandardCharsets.UTF_8.name()));
        messaggio.setRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(destinatario));
        messaggio.setSubject(oggetto, StandardCharsets.UTF_8.name());

        MimeBodyPart parteTesto = new MimeBodyPart();
        parteTesto.setText(testo, StandardCharsets.UTF_8.name());
        MimeBodyPart parteHtml = new MimeBodyPart();
        parteHtml.setContent(html, "text/html; charset=UTF-8");
        MimeMultipart alternative = new MimeMultipart("alternative");
        alternative.addBodyPart(parteTesto);
        alternative.addBodyPart(parteHtml);
        MimeBodyPart corpo = new MimeBodyPart();
        corpo.setContent(alternative);

        if (immagine != null) {
            MimeBodyPart img = new MimeBodyPart();
            img.setDataHandler(new DataHandler(new ByteArrayDataSource(immagine.contenuto(), immagine.mimeType())));
            img.setContentID("<" + immagine.id() + ">");
            img.setDisposition(MimeBodyPart.INLINE);
            img.setFileName(immagine.id() + (immagine.mimeType().endsWith("png") ? ".png" : ".jpg"));
            MimeMultipart related = new MimeMultipart("related");
            related.addBodyPart(corpo);
            related.addBodyPart(img);
            corpo = new MimeBodyPart();
            corpo.setContent(related);
        }

        MimeMultipart parti = new MimeMultipart();
        parti.addBodyPart(corpo);
        if (allegato != null) {
            MimeBodyPart file = new MimeBodyPart();
            file.setDataHandler(new DataHandler(new ByteArrayDataSource(allegato, "application/pdf")));
            file.setFileName(nomeAllegato);
            file.setDisposition(MimeBodyPart.ATTACHMENT);
            parti.addBodyPart(file);
        }
        messaggio.setContent(parti);

        ByteArrayOutputStream uscita = new ByteArrayOutputStream();
        messaggio.writeTo(uscita);
        return uscita.toByteArray();
    }

    /** Testo e HTML sono alternative dello stesso messaggio; l'allegato sta accanto a entrambe. */
    static byte[] mime(String mittente, String destinatario, String oggetto, CorpoEmail corpo,
                       String nomeAllegato, byte[] allegato) throws MessagingException, IOException {
        MimeMessage messaggio = new MimeMessage(Session.getInstance(new Properties()));
        messaggio.setFrom(new InternetAddress(mittente));
        messaggio.setRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(destinatario));
        messaggio.setSubject(oggetto, StandardCharsets.UTF_8.name());

        MimeBodyPart testo = new MimeBodyPart();
        testo.setText(corpo.testo(), StandardCharsets.UTF_8.name());
        MimeBodyPart contenuto = testo;
        if (corpo.html() != null) {
            MimeBodyPart html = new MimeBodyPart();
            html.setContent(corpo.html(), "text/html; charset=UTF-8");
            MimeMultipart alternative = new MimeMultipart("alternative");
            alternative.addBodyPart(testo);
            alternative.addBodyPart(html);
            contenuto = new MimeBodyPart();
            contenuto.setContent(alternative);
        }
        MimeMultipart parti = new MimeMultipart();
        parti.addBodyPart(contenuto);
        if (allegato != null) {
            MimeBodyPart file = new MimeBodyPart();
            file.setDataHandler(new DataHandler(new ByteArrayDataSource(allegato, "application/pdf")));
            file.setFileName(nomeAllegato);
            parti.addBodyPart(file);
        }
        messaggio.setContent(parti);

        ByteArrayOutputStream uscita = new ByteArrayOutputStream();
        messaggio.writeTo(uscita);
        return uscita.toByteArray();
    }
}
