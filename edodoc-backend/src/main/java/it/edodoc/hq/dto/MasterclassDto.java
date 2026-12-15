package it.edodoc.hq.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Masterclass gratuita chiesta dal sito (pagina /masterclass). */
public final class MasterclassDto {

    private MasterclassDto() {
    }

    /** {@code sito} è un campo nascosto del modulo: una persona lo lascia vuoto, un bot lo riempie. */
    public record Richiesta(
            @NotBlank(message = "Scrivi il tuo nome") @Size(max = 80, message = "Nome troppo lungo") String nome,
            @Size(max = 80, message = "Cognome troppo lungo") String cognome,
            @NotBlank(message = "Scrivi la tua email") @Email(message = "Questa email non sembra valida")
            @Size(max = 160, message = "Email troppo lunga") String email,
            @Size(max = 200) String sito) {
    }
}
