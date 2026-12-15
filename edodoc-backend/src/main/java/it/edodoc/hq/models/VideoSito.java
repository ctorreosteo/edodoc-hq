package it.edodoc.hq.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Video del sito edodoc.it: chiave = slug del caso (o della pagina) sul sito, il video sta su Cloudflare Stream. */
@Entity
@Table(name = "video_sito")
@Getter @Setter @NoArgsConstructor
public class VideoSito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String chiave;

    @Column(nullable = false, length = 200)
    private String titolo;

    @Column(name = "cloudflare_id", nullable = false, length = 64)
    private String cloudflareId;

    /** Immagine di copertina (URL); vuota = quella del sito, o la miniatura di Cloudflare. */
    @Column(length = 500)
    private String poster;

    @Column(nullable = false)
    private Boolean attivo = true;

    @Column(nullable = false)
    private Integer ordine = 0;

    @Column(name = "creato_il", nullable = false, updatable = false)
    private LocalDateTime creatoIl = LocalDateTime.now();

    @Column(name = "aggiornato_il", nullable = false)
    private LocalDateTime aggiornatoIl = LocalDateTime.now();
}
