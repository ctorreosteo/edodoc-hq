package it.edodoc.hq.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Richiesta della masterclass gratuita dal sito: chi l'ha chiesta e com'è andata l'email con il link. */
@Entity
@Table(name = "masterclass_richieste")
@Getter @Setter @NoArgsConstructor
public class MasterclassRichiesta {

    public enum Stato { DA_INVIARE, IN_INVIO, INVIATA, ERRORE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(length = 80)
    private String cognome;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(name = "contatto_id")
    private Long contattoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Stato stato = Stato.DA_INVIARE;

    @Column(nullable = false)
    private Integer tentativi = 0;

    @Column(name = "ultimo_errore", length = 500)
    private String ultimoErrore;

    @Column(name = "ultimo_tentativo_il")
    private LocalDateTime ultimoTentativoIl;

    @Column(name = "inviata_il")
    private LocalDateTime inviataIl;

    @Column(length = 45)
    private String ip;

    @Column(name = "creato_il", nullable = false, updatable = false)
    private LocalDateTime creatoIl = LocalDateTime.now();
}
