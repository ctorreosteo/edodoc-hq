import { useEffect, useRef, useState } from "react"
import { CloudUpload, ExternalLink, Film, Globe, Loader2, Pencil, Plus, Trash2, X } from "lucide-react"
import { Chip } from "@/components/chip"
import { Campo, Griglia } from "@/components/forms/campo"
import { Finestra } from "@/components/forms/finestra"
import { LuxHero } from "@/components/lux"
import { Cta, Pagina, Riquadro, Tabella } from "@/components/pagina"
import { Caricamento, Errore, Vuoto } from "@/components/stati"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { SheetNotice } from "@/components/ui/sheet-kit"
import { Switch } from "@/components/ui/switch"
import { useAzioni } from "@/contexts/azioni-context"
import { useDati } from "@/hooks/use-dati"
import { toast, toastErrore } from "@/lib/toast"
import { caricaVideoTus, validaVideo, VIDEO_ACCEPT } from "@/services/video-cloudflare"
import {
  anteprimaCloudflare, estraiIdCloudflare, playerCloudflare, videoSitoService, type SalvaVideoSito, type VideoSito as Video,
} from "@/services/video-sito-service"

const SITO = "https://www.edodoc.it"

const VUOTO: SalvaVideoSito = { chiave: "", titolo: "", cloudflareId: "", poster: null, attivo: true, ordine: 0 }

/**
 * Video del sito edodoc.it: per ogni caso (la chiave è lo slug della testimonianza) quale video di Cloudflare Stream
 * si vede. Si incolla l'ID di un video già su Cloudflare, oppure, con Cloudflare collegato, si carica il file da qui.
 */
export default function VideoSito() {
  const { versione, aggiorna } = useAzioni()
  const { dati, errore, riprova } = useDati(() => Promise.all([videoSitoService.elenco(), videoSitoService.cloudflare()]), [versione])
  const [modifica, setModifica] = useState<{ aperta: boolean; video: Video | null }>({ aperta: false, video: null })
  const [daTogliere, setDaTogliere] = useState<Video | null>(null)
  const [visto, setVisto] = useState<string | null>(null)

  if (errore) return <Errore messaggio={errore} onRiprova={riprova} />
  if (!dati) return <Caricamento />
  const [video, { attivo: cloudflareAttivo }] = dati
  const attivi = video.filter((v) => v.attivo).length

  const togli = async () => {
    if (!daTogliere) return
    try {
      await videoSitoService.elimina(daTogliere.id)
      toast.success("Video tolto dal sito", { description: "Il file resta su Cloudflare" })
      setDaTogliere(null)
      aggiorna()
    } catch (e) {
      toastErrore(e)
    }
  }

  return (
    <Pagina>
      <LuxHero ariaLabel="Video del sito" eyebrow="Sito edodoc.it" title="Video del sito"
        subtitle={video.length === 0 ? "Collega i video delle testimonianze ai casi del sito"
          : `${attivi} ${attivi === 1 ? "video visibile" : "video visibili"} sul sito, da Cloudflare Stream`}
        actions={<Cta icona={Plus} onClick={() => setModifica({ aperta: true, video: null })}>Nuovo video</Cta>} />

      <Riquadro titolo="Testimonianze" conteggio={video.length}
        descrizione="Ogni riga dice quale video mostra un caso del sito. Il sito si aggiorna entro 5 minuti dal salvataggio.">
        {video.length === 0 ? (
          <Vuoto icona={<Film aria-hidden />} titolo="Ancora nessun video" descrizione="Aggiungi un video e scegli il caso del sito in cui mostrarlo." />
        ) : (
          <Tabella>
            <thead>
              <tr><th>Video</th><th>Caso sul sito</th><th>ID Cloudflare</th><th>Stato</th><th className="w-24" /></tr>
            </thead>
            <tbody>
              {video.map((v) => (
                <tr key={v.id}>
                  <td>
                    <button type="button" className="flex items-center gap-3 text-left" onClick={() => setVisto(v.cloudflareId)} title="Guarda il video">
                      <img src={v.poster ?? anteprimaCloudflare(v.cloudflareId)} alt="" className="h-12 w-20 shrink-0 rounded-md bg-muted object-cover" loading="lazy" />
                      <strong className="line-clamp-2">{v.titolo}</strong>
                    </button>
                  </td>
                  <td>
                    <a className="inline-flex items-center gap-1 underline-offset-2 hover:underline" href={`${SITO}/testimonianze/${v.chiave}`} target="_blank" rel="noopener noreferrer">
                      {v.chiave}<ExternalLink className="size-3.5" aria-hidden />
                    </a>
                  </td>
                  <td><code className="text-xs">{v.cloudflareId}</code></td>
                  <td>{v.attivo ? <Chip tono="ok">Sul sito</Chip> : <Chip tono="muted">Nascosto</Chip>}</td>
                  <td>
                    <div className="flex justify-end gap-1">
                      <Button type="button" variant="ghost" size="icon" aria-label={`Modifica ${v.titolo}`} onClick={() => setModifica({ aperta: true, video: v })}><Pencil aria-hidden /></Button>
                      <Button type="button" variant="ghost" size="icon" aria-label={`Togli ${v.titolo}`} onClick={() => setDaTogliere(v)}><Trash2 aria-hidden /></Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </Tabella>
        )}
      </Riquadro>

      <VideoDialog aperta={modifica.aperta} video={modifica.video} cloudflareAttivo={cloudflareAttivo}
        onOpenChange={(aperta) => setModifica((m) => ({ ...m, aperta }))} onSalvato={aggiorna} />

      <Finestra open={!!daTogliere} onOpenChange={(o) => !o && setDaTogliere(null)} titolo="Togliere il video dal sito?"
        descrizione={daTogliere ? `«${daTogliere.titolo}» non si vedrà più sul sito: il caso tornerà al video di prima. Il file resta su Cloudflare.` : undefined}
        salva={togli} etichettaSalva="Togli">
        <span />
      </Finestra>

      {visto ? <Anteprima id={visto} onChiudi={() => setVisto(null)} /> : null}
    </Pagina>
  )
}

function Anteprima({ id, onChiudi }: { id: string; onChiudi: () => void }) {
  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-black/70 p-4" role="dialog" aria-label="Anteprima del video" onClick={onChiudi}>
      <div className="relative w-full max-w-3xl" onClick={(e) => e.stopPropagation()}>
        <button type="button" className="absolute -top-10 right-0 text-white" onClick={onChiudi} aria-label="Chiudi"><X /></button>
        <div className="aspect-video w-full overflow-hidden rounded-xl bg-black">
          <iframe src={playerCloudflare(id)} title="Anteprima del video" className="h-full w-full" allow="accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture" allowFullScreen />
        </div>
      </div>
    </div>
  )
}

type StatoUpload = { fase: "fermo" } | { fase: "caricamento"; caricati: number; totale: number } | { fase: "elaborazione"; avanzamento: number | null }

function VideoDialog({ aperta, video, cloudflareAttivo, onOpenChange, onSalvato }: {
  aperta: boolean
  video: Video | null
  cloudflareAttivo: boolean
  onOpenChange: (aperta: boolean) => void
  onSalvato: () => void
}) {
  const [form, setForm] = useState<SalvaVideoSito>(VUOTO)
  const [inCorso, setInCorso] = useState(false)
  const [upload, setUpload] = useState<StatoUpload>({ fase: "fermo" })
  const annulla = useRef<AbortController | null>(null)
  const file = useRef<HTMLInputElement>(null)

  useEffect(() => {
    if (!aperta) return
    setForm(video ? { chiave: video.chiave, titolo: video.titolo, cloudflareId: video.cloudflareId, poster: video.poster, attivo: video.attivo, ordine: video.ordine } : VUOTO)
    setUpload({ fase: "fermo" })
  }, [aperta, video])

  useEffect(() => () => annulla.current?.abort(), [])

  const campo = <K extends keyof SalvaVideoSito>(k: K, v: SalvaVideoSito[K]) => setForm((f) => ({ ...f, [k]: v }))

  const carica = async (scelto: File) => {
    const err = validaVideo(scelto)
    if (err) return toast.error(err)
    const controllo = new AbortController()
    annulla.current = controllo
    try {
      setUpload({ fase: "caricamento", caricati: 0, totale: scelto.size })
      const { cloudflareId, uploadUrl } = await videoSitoService.avviaUpload(scelto.size, form.titolo || scelto.name)
      campo("cloudflareId", cloudflareId)
      await caricaVideoTus(scelto, uploadUrl, (caricati) => setUpload({ fase: "caricamento", caricati, totale: scelto.size }), controllo.signal)
      // Cloudflare elabora il video: il sito lo mostra appena è pronto, intanto si può già salvare
      for (let i = 0; i < 120 && !controllo.signal.aborted; i++) {
        const s = await videoSitoService.stato(cloudflareId).catch(() => null)
        if (s?.pronto) break
        if (s?.stato === "error") throw new Error(s.errore ?? "Cloudflare non è riuscito a elaborare il video")
        setUpload({ fase: "elaborazione", avanzamento: s?.avanzamento ?? null })
        await new Promise((r) => setTimeout(r, 5000))
      }
      setUpload({ fase: "fermo" })
      toast.success("Video caricato su Cloudflare")
    } catch (e) {
      setUpload({ fase: "fermo" })
      if (!controllo.signal.aborted) toastErrore(e)
    }
  }

  const salva = async () => {
    setInCorso(true)
    try {
      const corpo = { ...form, cloudflareId: estraiIdCloudflare(form.cloudflareId), poster: form.poster?.trim() || null }
      if (video) await videoSitoService.aggiorna(video.id, corpo)
      else await videoSitoService.crea(corpo)
      toast.success(video ? "Video salvato" : "Video aggiunto", { description: "Sul sito entro 5 minuti" })
      onSalvato()
      onOpenChange(false)
    } catch (e) {
      toastErrore(e)
    } finally {
      setInCorso(false)
    }
  }

  const id = estraiIdCloudflare(form.cloudflareId)
  const idValido = /^[0-9a-f]{32}$/.test(id)

  return (
    <Finestra open={aperta} onOpenChange={onOpenChange} titolo={video ? "Modifica video" : "Nuovo video"} salva={salva} inCorso={inCorso}
      disabilitaSalva={upload.fase !== "fermo"} larga
      descrizione="La chiave è lo slug del caso sul sito: è l'ultima parte dell'indirizzo, dopo /testimonianze/.">
      <Griglia>
        <Campo etichetta="Titolo" id="vs-titolo">
          <Input id="vs-titolo" value={form.titolo} onChange={(e) => campo("titolo", e.target.value)} placeholder="Angelo: Cambio Mindset, Cambio di Vita" required />
        </Campo>
        <Campo etichetta="Chiave del caso sul sito" id="vs-chiave">
          <Input id="vs-chiave" value={form.chiave} onChange={(e) => campo("chiave", e.target.value.trim().toLowerCase())} placeholder="angelo-cambio-mindset-cambio-di-vita" required />
        </Campo>
      </Griglia>

      <Campo etichetta="ID del video su Cloudflare" id="vs-cf">
        <div className="flex gap-2">
          <Input id="vs-cf" value={form.cloudflareId} onChange={(e) => campo("cloudflareId", e.target.value)} placeholder="Incolla l'ID o il link del video" className="font-mono" />
          {cloudflareAttivo ? (
            <>
              <Button type="button" variant="outline" onClick={() => file.current?.click()} disabled={upload.fase !== "fermo"}>
                <CloudUpload aria-hidden />Carica
              </Button>
              <input ref={file} type="file" accept={VIDEO_ACCEPT} className="hidden" onChange={(e) => {
                const f = e.target.files?.[0]
                e.target.value = ""
                if (f) void carica(f)
              }} />
            </>
          ) : null}
        </div>
      </Campo>
      {!cloudflareAttivo ? (
        <SheetNotice tone="info">Cloudflare non è collegato al gestionale: carica il video dal pannello di Cloudflare Stream e incolla qui il suo ID. Il video deve essere pubblico (senza «Require Signed URLs»).</SheetNotice>
      ) : null}
      {upload.fase === "caricamento" ? (
        <SheetNotice tone="info"><Loader2 className="inline size-4 animate-spin" aria-hidden /> Caricamento {Math.round((upload.caricati * 100) / Math.max(1, upload.totale))}%</SheetNotice>
      ) : upload.fase === "elaborazione" ? (
        <SheetNotice tone="info"><Loader2 className="inline size-4 animate-spin" aria-hidden /> Cloudflare sta elaborando il video{upload.avanzamento != null ? ` (${upload.avanzamento}%)` : ""}…</SheetNotice>
      ) : null}

      {idValido ? (
        <div className="aspect-video w-full overflow-hidden rounded-xl bg-black">
          <iframe key={id} src={playerCloudflare(id)} title="Anteprima del video" className="h-full w-full" allow="encrypted-media; picture-in-picture" allowFullScreen />
        </div>
      ) : null}

      <Griglia>
        <Campo etichetta="Copertina (facoltativa)" id="vs-poster">
          <Input id="vs-poster" value={form.poster ?? ""} onChange={(e) => campo("poster", e.target.value)} placeholder="https://… (vuota = quella del sito)" />
        </Campo>
        <Campo etichetta="Ordine" id="vs-ordine">
          <Input id="vs-ordine" type="number" min="0" value={form.ordine} onChange={(e) => campo("ordine", Number(e.target.value) || 0)} />
        </Campo>
      </Griglia>
      <label className="flex items-center gap-3 text-sm">
        <Switch checked={form.attivo} onCheckedChange={(v) => campo("attivo", v)} />
        <span><Globe className="mr-1 inline size-4" aria-hidden />Visibile sul sito</span>
      </label>
    </Finestra>
  )
}
