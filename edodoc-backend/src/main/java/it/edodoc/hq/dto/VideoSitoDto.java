package it.edodoc.hq.dto;

import it.edodoc.hq.models.VideoSito;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class VideoSitoDto {

    private VideoSitoDto() {
    }

    /** Per il gestionale. */
    public record Riga(Long id, String chiave, String titolo, String cloudflareId, String poster, boolean attivo, int ordine,
                       LocalDateTime aggiornatoIl) {
        public static Riga da(VideoSito v) {
            return new Riga(v.getId(), v.getChiave(), v.getTitolo(), v.getCloudflareId(), v.getPoster(), v.getAttivo(),
                    v.getOrdine(), v.getAggiornatoIl());
        }
    }

    /** Per il sito: solo i video attivi, senza dati interni. */
    public record Pubblico(String chiave, String titolo, String cloudflareId, String poster) {
        public static Pubblico da(VideoSito v) {
            return new Pubblico(v.getChiave(), v.getTitolo(), v.getCloudflareId(), v.getPoster());
        }
    }

    public record Salva(
            @NotBlank(message = "Scrivi la chiave: lo slug del caso sul sito")
            @Size(max = 120) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*", message = "La chiave usa solo lettere minuscole, numeri e trattini (es. angelo-cambio-di-vita)")
            String chiave,
            @NotBlank(message = "Scrivi il titolo") @Size(max = 200) String titolo,
            @NotBlank(message = "Incolla l'ID del video su Cloudflare")
            @Pattern(regexp = "[0-9a-fA-F]{32}", message = "L'ID Cloudflare è di 32 caratteri esadecimali (es. 643e9791b1cf15dc357c53015d6f57d9)")
            String cloudflareId,
            @Size(max = 500) @Pattern(regexp = "^$|https://\\S+", message = "La copertina deve essere un indirizzo https") String poster,
            Boolean attivo,
            @PositiveOrZero Integer ordine) {
    }

    /** Carica un file su Cloudflare direttamente dal browser (tus), come per le lezioni dei corsi. */
    public record AvviaUpload(@Positive(message = "Il file è vuoto") long dimensioneBytes, @Size(max = 200) String titolo) {
    }

    public record Upload(String cloudflareId, String uploadUrl) {
    }

    public record Cloudflare(boolean attivo) {
    }
}
