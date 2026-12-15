import { api } from "./api-client"

/** Video del sito edodoc.it (testimonianze): quale video di Cloudflare Stream mostra ogni caso. */
export type VideoSito = {
  id: number
  /** Slug del caso sul sito (es. angelo-cambio-mindset-cambio-di-vita) */
  chiave: string
  titolo: string
  cloudflareId: string
  poster: string | null
  attivo: boolean
  ordine: number
  aggiornatoIl: string
}

export type SalvaVideoSito = Pick<VideoSito, "chiave" | "titolo" | "cloudflareId" | "attivo" | "ordine"> & { poster: string | null }

/** stato: pendingupload, downloading, queued, inprogress, ready, error */
export type StatoVideoCloudflare = { pronto: boolean; stato: string; avanzamento: number | null; errore: string | null; durataSecondi: number | null }

export const videoSitoService = {
  elenco: () => api.get<VideoSito[]>("/video-sito"),
  cloudflare: () => api.get<{ attivo: boolean }>("/video-sito/cloudflare"),
  crea: (corpo: SalvaVideoSito) => api.post<VideoSito>("/video-sito", corpo),
  aggiorna: (id: number, corpo: SalvaVideoSito) => api.put<VideoSito>(`/video-sito/${id}`, corpo),
  elimina: (id: number) => api.delete<void>(`/video-sito/${id}`),
  /** Il file va direttamente da browser a Cloudflare (tus); l'ID arriva subito, il video è pronto dopo l'elaborazione. */
  avviaUpload: (dimensioneBytes: number, titolo: string) =>
    api.post<{ cloudflareId: string; uploadUrl: string }>("/video-sito/upload", { dimensioneBytes, titolo }),
  stato: (cloudflareId: string) => api.get<StatoVideoCloudflare>(`/video-sito/cloudflare/${cloudflareId}`),
}

/** Indirizzi pubblici di Cloudflare Stream: funzionano per i video senza URL firmati, come quelli del sito. */
export const anteprimaCloudflare = (id: string) => `https://videodelivery.net/${id}/thumbnails/thumbnail.jpg?height=180`
export const playerCloudflare = (id: string) => `https://iframe.videodelivery.net/${id}`

/** L'ID è di 32 caratteri esadecimali; si accetta anche un link di Cloudflare incollato per intero. */
export function estraiIdCloudflare(testo: string): string {
  const m = testo.trim().match(/[0-9a-f]{32}/i)
  return m ? m[0].toLowerCase() : testo.trim()
}
