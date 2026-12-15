package it.edodoc.hq.repositories;

import it.edodoc.hq.models.VideoSito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VideoSitoRepository extends JpaRepository<VideoSito, Long> {

    List<VideoSito> findAllByOrderByOrdineAscTitoloAsc();

    List<VideoSito> findByAttivoTrueOrderByOrdineAscTitoloAsc();

    Optional<VideoSito> findByChiaveIgnoreCase(String chiave);
}
