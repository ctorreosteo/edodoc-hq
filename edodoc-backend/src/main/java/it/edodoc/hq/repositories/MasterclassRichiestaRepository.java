package it.edodoc.hq.repositories;

import it.edodoc.hq.models.MasterclassRichiesta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MasterclassRichiestaRepository extends JpaRepository<MasterclassRichiesta, Long> {

    @Query("SELECT COUNT(r) FROM MasterclassRichiesta r WHERE LOWER(r.email) = LOWER(:email) AND r.creatoIl >= :dal")
    long contaPerEmailDal(@Param("email") String email, @Param("dal") LocalDateTime dal);

    /**
     * Prende in carico l'invio: 1 se la richiesta era da spedire (o ferma in IN_INVIO da prima di {@code bloccataPrima},
     * cioè un'istanza caduta a metà), 0 se è già spedita o un altro thread l'ha appena presa.
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE MasterclassRichiesta r SET r.stato = it.edodoc.hq.models.MasterclassRichiesta.Stato.IN_INVIO, "
            + "r.tentativi = r.tentativi + 1, r.ultimoTentativoIl = :adesso "
            + "WHERE r.id = :id AND (r.stato = it.edodoc.hq.models.MasterclassRichiesta.Stato.DA_INVIARE "
            + " OR r.stato = it.edodoc.hq.models.MasterclassRichiesta.Stato.ERRORE "
            + " OR (r.stato = it.edodoc.hq.models.MasterclassRichiesta.Stato.IN_INVIO AND r.ultimoTentativoIl < :bloccataPrima))")
    int prendiInCarico(@Param("id") long id, @Param("adesso") LocalDateTime adesso,
                       @Param("bloccataPrima") LocalDateTime bloccataPrima);

    /** Richieste ancora senza email: create dopo {@code dal} e prima di {@code createPrima}, con tentativi rimasti. */
    @Query("SELECT r.id FROM MasterclassRichiesta r WHERE r.creatoIl >= :dal AND r.creatoIl < :createPrima "
            + "AND r.tentativi < :maxTentativi "
            + "AND r.stato <> it.edodoc.hq.models.MasterclassRichiesta.Stato.INVIATA "
            + "AND (r.ultimoTentativoIl IS NULL OR r.ultimoTentativoIl < :riprovaPrima) ORDER BY r.creatoIl")
    List<Long> daRiprovare(@Param("dal") LocalDateTime dal, @Param("createPrima") LocalDateTime createPrima,
                           @Param("maxTentativi") int maxTentativi, @Param("riprovaPrima") LocalDateTime riprovaPrima);
}
