package it.edodoc.hq.services;

import it.edodoc.hq.dto.VideoSitoDto;
import it.edodoc.hq.exception.ConflittoException;
import it.edodoc.hq.exception.RisorsaNonTrovataException;
import it.edodoc.hq.models.VideoSito;
import it.edodoc.hq.repositories.VideoSitoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Video del sito (testimonianze): il gestionale decide quale video di Cloudflare Stream mostra ogni caso.
 * Il video si carica da qui quando Cloudflare è collegato, oppure si incolla l'ID di un video già su Cloudflare.
 * Togliere una riga non elimina il video da Cloudflare: può essere stato caricato a mano o servire altrove.
 */
@Service
public class VideoSitoService {

    private final VideoSitoRepository repository;
    private final CloudflareStreamService cloudflare;

    public VideoSitoService(VideoSitoRepository repository, CloudflareStreamService cloudflare) {
        this.repository = repository;
        this.cloudflare = cloudflare;
    }

    @Transactional(readOnly = true)
    public List<VideoSitoDto.Riga> elenco() {
        return repository.findAllByOrderByOrdineAscTitoloAsc().stream().map(VideoSitoDto.Riga::da).toList();
    }

    @Transactional(readOnly = true)
    public List<VideoSitoDto.Pubblico> pubblici() {
        return repository.findByAttivoTrueOrderByOrdineAscTitoloAsc().stream().map(VideoSitoDto.Pubblico::da).toList();
    }

    @Transactional
    public VideoSitoDto.Riga crea(VideoSitoDto.Salva r) {
        VideoSito v = new VideoSito();
        applica(v, r);
        return VideoSitoDto.Riga.da(repository.save(v));
    }

    @Transactional
    public VideoSitoDto.Riga aggiorna(Long id, VideoSitoDto.Salva r) {
        VideoSito v = trova(id);
        applica(v, r);
        v.setAggiornatoIl(LocalDateTime.now());
        return VideoSitoDto.Riga.da(v);
    }

    @Transactional
    public void elimina(Long id) {
        repository.delete(trova(id));
    }

    public VideoSitoDto.Cloudflare cloudflare() {
        return new VideoSitoDto.Cloudflare(cloudflare.isAttivo());
    }

    /** Il browser carica il file direttamente su Cloudflare; poi si salva la riga con l'ID ricevuto. */
    public VideoSitoDto.Upload avviaUpload(VideoSitoDto.AvviaUpload r) {
        CloudflareStreamService.UploadTus upload = cloudflare.creaUploadPubblico(r.dimensioneBytes(),
                r.titolo() == null || r.titolo().isBlank() ? "Video del sito" : "Sito: " + r.titolo().trim());
        return new VideoSitoDto.Upload(upload.uid(), upload.uploadUrl());
    }

    public CloudflareStreamService.InfoVideo stato(String cloudflareId) {
        return cloudflare.leggi(cloudflareId);
    }

    private void applica(VideoSito v, VideoSitoDto.Salva r) {
        String chiave = r.chiave().trim().toLowerCase(Locale.ROOT);
        repository.findByChiaveIgnoreCase(chiave)
                .filter(altro -> !altro.getId().equals(v.getId()))
                .ifPresent(altro -> {
                    throw new ConflittoException("C'è già un video per «" + chiave + "»: " + altro.getTitolo());
                });
        v.setChiave(chiave);
        v.setTitolo(r.titolo().trim());
        v.setCloudflareId(r.cloudflareId().trim().toLowerCase(Locale.ROOT));
        v.setPoster(r.poster() == null || r.poster().isBlank() ? null : r.poster().trim());
        v.setAttivo(r.attivo() == null || r.attivo());
        v.setOrdine(r.ordine() == null ? 0 : r.ordine());
    }

    private VideoSito trova(Long id) {
        return repository.findById(id).orElseThrow(() -> new RisorsaNonTrovataException("Video non trovato"));
    }
}
