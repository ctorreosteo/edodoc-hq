import { useEffect, useRef, useState } from "react"
import { Plus, RotateCcw, Trash2 } from "lucide-react"
import { useAzioni } from "@/contexts/azioni-context"
import { Campo, Griglia, Scelta } from "@/components/forms/campo"
import { Finestra } from "@/components/forms/finestra"
import { PazienteCombobox } from "@/components/forms/paziente-combobox"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { SheetNotice } from "@/components/ui/sheet-kit"
import { euro } from "@/lib/format"
import { PIANO_PAGAMENTO, TIPO_PERCORSO } from "@/lib/etichette"
import { cadenzaMesi, dividi, erroreRate, totaleRate, ugualiAlListino } from "@/lib/rate-percorso"
import { toast, toastErrore } from "@/lib/toast"
import { oggiIso } from "@/lib/utils"
import { percorsiService } from "@/services/gestionale"
import type { AnteprimaPercorso, RataSuMisura } from "@/types"

const CADENZE: Record<string, string> = { "1": "Ogni mese", "2": "Ogni 2 mesi", "3": "Ogni 3 mesi", "4": "Ogni 4 mesi", "6": "Ogni 6 mesi" }

/**
 * Nuovo acquisto: si parte dal listino (con l'acconto già versato scalato) e, per i pazienti con un accordo diverso,
 * si cambiano prezzo, numero di rate, cadenza, importi e scadenze. Le rate su misura sostituiscono quelle del listino.
 */
export function PercorsoDialog({ open, onOpenChange, pazienteId }: { open: boolean; onOpenChange: (a: boolean) => void; pazienteId?: number }) {
  const { aggiorna } = useAzioni()
  const [paziente, setPaziente] = useState<number | null>(null)
  const [tipo, setTipo] = useState("METODO_BUSSOLA")
  const [piano, setPiano] = useState("UNICO")
  const [inizio, setInizio] = useState(oggiIso())
  const [anteprima, setAnteprima] = useState<AnteprimaPercorso | null>(null)
  const [rate, setRate] = useState<RataSuMisura[]>([])
  // Toccate a mano: cambiando servizio, pagamento o inizio non si sovrascrivono
  const [suMisura, setSuMisura] = useState(false)
  const suMisuraRef = useRef(false)
  useEffect(() => {
    suMisuraRef.current = suMisura
  }, [suMisura])
  const [inCorso, setInCorso] = useState(false)

  useEffect(() => {
    if (!open) return
    setPaziente(pazienteId ?? null)
    setTipo("METODO_BUSSOLA")
    setPiano("UNICO")
    setInizio(oggiIso())
    setSuMisura(false)
    suMisuraRef.current = false
  }, [open, pazienteId])

  // Il piano del listino per questo paziente: base di partenza finché non si personalizza
  useEffect(() => {
    if (!open || !inizio) return
    let attuale = true
    percorsiService.anteprima({ pazienteId: paziente ?? undefined, tipo, pianoPagamento: piano, dataInizio: inizio })
      .then((a) => {
        if (!attuale) return
        setAnteprima(a)
        if (!suMisuraRef.current) setRate(a.rate)
      })
      .catch(toastErrore)
    return () => {
      attuale = false
    }
  }, [open, paziente, tipo, piano, inizio])

  const listino = anteprima?.rate ?? []
  const totale = totaleRate(rate)
  const cadenza = cadenzaMesi(rate, tipo === "MANTENIMENTO" ? 6 : piano === "RATE" ? 2 : 1)
  const personalizzato = suMisura && !ugualiAlListino(rate, listino)
  const errore = erroreRate(rate)

  const cambiaRate = (nuove: RataSuMisura[]) => {
    setRate(nuove)
    setSuMisura(true)
    suMisuraRef.current = true
  }
  const cambiaRata = (i: number, patch: Partial<RataSuMisura>) => cambiaRate(rate.map((r, j) => (j === i ? { ...r, ...patch } : r)))
  const primaScadenza = rate[0]?.scadenza || inizio

  const tornaAlListino = () => {
    setSuMisura(false)
    suMisuraRef.current = false
    setRate(listino)
  }

  const salva = async () => {
    if (!paziente) return toastErrore(new Error("Scegli il paziente"))
    if (errore) return toastErrore(new Error(errore))
    setInCorso(true)
    try {
      await percorsiService.crea({
        pazienteId: paziente, tipo, pianoPagamento: piano, dataInizio: inizio,
        ...(personalizzato ? { rate } : {}),
      })
      toast.success(personalizzato ? "Acquisto creato con prezzo e rate su misura" : "Acquisto creato con le sue rate")
      aggiorna()
      onOpenChange(false)
    } catch (e) {
      toastErrore(e)
    } finally {
      setInCorso(false)
    }
  }

  const acconto = anteprima?.accontoVersato ?? 0

  return (
    <Finestra open={open} onOpenChange={onOpenChange} titolo="Nuovo acquisto" salva={salva} inCorso={inCorso} larga disabilitaSalva={!!errore}
      descrizione="Registra cosa ha acquistato il paziente. Le rate partono dal listino e si possono cambiare per questo paziente.">
      <Campo etichetta="Paziente" id="percorso-paziente">
        <PazienteCombobox id="percorso-paziente" valore={paziente} onChange={setPaziente} disabled={!!pazienteId} />
      </Campo>
      <Griglia>
        <Campo etichetta="Servizio" id="percorso-tipo"><Scelta id="percorso-tipo" valore={tipo} onChange={setTipo} opzioni={TIPO_PERCORSO} /></Campo>
        <Campo etichetta="Pagamento (listino)" id="percorso-piano"><Scelta id="percorso-piano" valore={piano} onChange={setPiano} opzioni={PIANO_PAGAMENTO} /></Campo>
        <Campo etichetta="Inizio" id="percorso-inizio"><Input id="percorso-inizio" type="date" value={inizio} onChange={(e) => setInizio(e.target.value)} required /></Campo>
      </Griglia>

      <div className="grid gap-3 rounded-xl border p-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <p className="text-sm font-semibold">
            Prezzo e rate {personalizzato ? <span className="ml-1 rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800 dark:bg-amber-400/15 dark:text-amber-200">Su misura</span> : <span className="ml-1 text-xs font-normal text-muted-foreground">da listino</span>}
          </p>
          {personalizzato ? (
            <Button type="button" variant="ghost" size="sm" onClick={tornaAlListino}><RotateCcw aria-hidden />Torna al listino</Button>
          ) : null}
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <Campo etichetta="Totale da incassare" id="percorso-totale">
            <Input id="percorso-totale" type="number" inputMode="decimal" min="0" step="0.01" value={totale || ""}
              onChange={(e) => cambiaRate(dividi(Number(e.target.value), rate.length || 1, primaScadenza, cadenza))} />
          </Campo>
          <Campo etichetta="Numero di rate" id="percorso-numero">
            <Input id="percorso-numero" type="number" inputMode="numeric" min="1" max="24" step="1" value={rate.length || ""}
              onChange={(e) => cambiaRate(dividi(totale, Number(e.target.value), primaScadenza, cadenza))} />
          </Campo>
          <Campo etichetta="Cadenza" id="percorso-cadenza">
            <Scelta id="percorso-cadenza" valore={String(cadenza)} opzioni={CADENZE}
              onChange={(v) => cambiaRate(dividi(totale, rate.length || 1, primaScadenza, Number(v)))} />
          </Campo>
        </div>

        <ol className="grid gap-2">
          {rate.map((r, i) => (
            <li key={i} className="grid grid-cols-[1.75rem_minmax(0,1fr)_minmax(0,1fr)_2rem] items-center gap-2">
              <span className="text-sm tabular-nums text-muted-foreground">{i + 1}.</span>
              <Input type="date" aria-label={`Scadenza rata ${i + 1}`} value={r.scadenza} onChange={(e) => cambiaRata(i, { scadenza: e.target.value })} />
              <Input type="number" inputMode="decimal" min="0" step="0.01" aria-label={`Importo rata ${i + 1}`} value={r.importo || ""}
                onChange={(e) => cambiaRata(i, { importo: Number(e.target.value) })} />
              <Button type="button" variant="ghost" size="icon" aria-label={`Togli la rata ${i + 1}`} disabled={rate.length === 1}
                onClick={() => cambiaRate(rate.filter((_, j) => j !== i))}>
                <Trash2 aria-hidden />
              </Button>
            </li>
          ))}
        </ol>
        <div className="flex flex-wrap items-center justify-between gap-2">
          <Button type="button" variant="outline" size="sm" disabled={rate.length >= 24}
            onClick={() => {
              const ultima = rate[rate.length - 1]
              const dopo = ultima ? dividi(0, 2, ultima.scadenza, cadenza)[1].scadenza : inizio
              cambiaRate([...rate, { importo: ultima?.importo ?? 0, scadenza: dopo }])
            }}>
            <Plus aria-hidden />Aggiungi una rata
          </Button>
          <span className="text-sm">
            {rate.length === 1 ? "Pagamento unico" : `${rate.length} rate`} · <b className="tabular-nums">{euro(totale)}</b>
          </span>
        </div>
      </div>

      {errore ? <SheetNotice tone="danger">{errore}</SheetNotice> : acconto > 0 ? (
        <SheetNotice tone="info">
          {`Acconto già versato: ${euro(acconto)}. Il totale dell'acquisto è acconto più rate (${euro(acconto + totale)}). `}
          {piano === "UNICO" && !personalizzato ? "Nel listino in anticipo l'acconto è già scalato." : "Scrivi nelle rate quanto resta da incassare."}
        </SheetNotice>
      ) : null}
    </Finestra>
  )
}
