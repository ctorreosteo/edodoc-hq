import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { AlertTriangle, KeyRound, Loader2, MousePointerClick, RefreshCw, SlidersHorizontal, ToggleRight, TriangleAlert } from 'lucide-react'
import { toast } from '@/lib/toast'
import { LuxHero, LuxKpi } from '@/components/lux'
import { ConfigLista, type FiltroConfig } from '@/components/configurazione/config-lista'
import { ConfigDettaglio } from '@/components/configurazione/config-dettaglio'
import { configAdminService, type VariabileConfig } from '@/services/config-admin-service'
import { CATEGORIE_CONFIG, avvisiConfig, categoriaConfig, isAcceso, valoreBooleano } from '@/lib/config-categorie'
import '@/style/lux-configurazione.css'

/*
  Configurazione (solo admin): tutte le variabili della tabella config del backend, con la loro spiegazione.
  Console a due colonne come Funzioni: elenco (ricerca, filtri, gruppi, interruttori dalla riga) e dettaglio
  (spiegazione ed editor). La variabile scelta sta nell'indirizzo (?v=CHIAVE), così un link la apre.
  Le variabili nascono con le migrazioni: qui si cambia solo il valore.
*/

const normalizza = (s: string) => s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '')
const FILTRI: FiltroConfig[] = ['tutte', 'interruttori', 'accesi', 'spenti', 'segrete']

export default function Configurazione() {
  const [variabili, setVariabili] = useState<VariabileConfig[] | null>(null)
  const [errore, setErrore] = useState<string | null>(null)
  const [caricamento, setCaricamento] = useState(true)
  const [query, setQuery] = useState('')
  const [categoria, setCategoria] = useState<string>('tutte')
  const [filtro, setFiltro] = useState<FiltroConfig>('tutte')
  const [inSalvataggio, setInSalvataggio] = useState<string | null>(null)
  const [bozze, setBozze] = useState<Record<string, string>>({})
  const [searchParams, setSearchParams] = useSearchParams()
  const [vistaMobile, setVistaMobile] = useState<'lista' | 'dettaglio'>(() => (searchParams.get('v') ? 'dettaglio' : 'lista'))
  const searchRef = useRef<HTMLInputElement>(null)

  const carica = useCallback(async () => {
    setCaricamento(true)
    setErrore(null)
    try {
      setVariabili(await configAdminService.elenco())
    } catch (e) {
      setErrore(e instanceof Error && e.message ? e.message : 'Configurazione non disponibile')
    } finally {
      setCaricamento(false)
    }
  }, [])

  useEffect(() => {
    void carica()
  }, [carica])

  // Uscendo con modifiche non salvate il browser chiede conferma
  useEffect(() => {
    if (Object.keys(bozze).length === 0) return
    const onBeforeUnload = (e: BeforeUnloadEvent) => {
      e.preventDefault()
    }
    window.addEventListener('beforeunload', onBeforeUnload)
    return () => window.removeEventListener('beforeunload', onBeforeUnload)
  }, [bozze])

  const elenco = useMemo(() => variabili ?? [], [variabili])
  const chiavi = useMemo(() => new Set(elenco.map((v) => v.chiave)), [elenco])
  const parole = useMemo(() => normalizza(query).split(/\s+/).filter(Boolean), [query])

  const passaFiltro = useCallback((v: VariabileConfig, f: FiltroConfig) => {
    if (f === 'tutte') return true
    if (f === 'segrete') return v.segreta
    if (v.tipo !== 'BOOLEANO' || v.segreta) return false
    if (f === 'accesi') return isAcceso(v.valore)
    if (f === 'spenti') return !isAcceso(v.valore)
    return true
  }, [])

  const passaRicerca = useCallback(
    (v: VariabileConfig) => {
      if (parole.length === 0) return true
      const testo = normalizza(`${v.chiave.replace(/_/g, ' ')} ${v.chiave} ${v.descrizione ?? ''} ${v.segreta ? '' : v.valore ?? ''}`)
      return parole.every((p) => testo.includes(p))
    },
    [parole],
  )

  const nelGruppo = useCallback(
    (v: VariabileConfig) => categoria === 'tutte' || categoriaConfig(v.chiave).id === categoria,
    [categoria],
  )

  const filtrate = useMemo(
    () => elenco.filter((v) => nelGruppo(v) && passaFiltro(v, filtro) && passaRicerca(v)),
    [elenco, nelGruppo, filtro, passaFiltro, passaRicerca],
  )

  const gruppi = useMemo(
    () =>
      CATEGORIE_CONFIG.map((cat) => ({ cat, righe: filtrate.filter((v) => categoriaConfig(v.chiave).id === cat.id) })).filter(
        (g) => g.righe.length > 0,
      ),
    [filtrate],
  )
  const ordinate = useMemo(() => gruppi.flatMap((g) => g.righe), [gruppi])

  const conteggiFiltri = useMemo(() => {
    const base = elenco.filter((v) => nelGruppo(v) && passaRicerca(v))
    const c = {} as Record<FiltroConfig, number>
    for (const f of FILTRI) c[f] = base.filter((v) => passaFiltro(v, f)).length
    return c
  }, [elenco, nelGruppo, passaFiltro, passaRicerca])

  const conteggiCategorie = useMemo(() => {
    const m = new Map<string, number>()
    for (const v of elenco) {
      if (!passaFiltro(v, filtro) || !passaRicerca(v)) continue
      const id = categoriaConfig(v.chiave).id
      m.set(id, (m.get(id) ?? 0) + 1)
    }
    return m
  }, [elenco, filtro, passaFiltro, passaRicerca])

  const chiaveParam = searchParams.get('v')
  const selezionata = useMemo(() => {
    if (chiaveParam && chiavi.has(chiaveParam)) return chiaveParam
    return ordinate[0]?.chiave ?? null
  }, [chiaveParam, chiavi, ordinate])
  const variabile = elenco.find((v) => v.chiave === selezionata) ?? null

  const scorriA = (chiave: string) =>
    requestAnimationFrame(() => document.querySelector(`[data-chiave="${chiave}"]`)?.scrollIntoView({ block: 'nearest' }))

  const seleziona = useCallback(
    (chiave: string, mostraDettaglio = true) => {
      setSearchParams(
        (prev) => {
          const next = new URLSearchParams(prev)
          next.set('v', chiave)
          return next
        },
        { replace: true },
      )
      if (mostraDettaglio) setVistaMobile('dettaglio')
    },
    [setSearchParams],
  )

  // Apre una variabile citata in una spiegazione: se i filtri la nascondono, li azzera
  const apri = useCallback(
    (chiave: string) => {
      const v = elenco.find((x) => x.chiave === chiave)
      if (v && !filtrate.includes(v)) {
        setQuery('')
        setFiltro('tutte')
        setCategoria('tutte')
      }
      seleziona(chiave)
      scorriA(chiave)
    },
    [elenco, filtrate, seleziona],
  )

  // "/" porta alla ricerca, Esc la svuota, ↑/↓ scorrono l'elenco
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null
      const inCampo =
        target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.tagName === 'SELECT' || target.isContentEditable)
      if (event.key === '/' && !inCampo) {
        event.preventDefault()
        setVistaMobile('lista')
        searchRef.current?.focus()
      } else if (event.key === 'Escape' && target === searchRef.current) {
        setQuery('')
        searchRef.current?.blur()
      } else if ((event.key === 'ArrowDown' || event.key === 'ArrowUp') && (!inCampo || target === searchRef.current)) {
        if (ordinate.length === 0) return
        event.preventDefault()
        const i = ordinate.findIndex((v) => v.chiave === selezionata)
        const j = event.key === 'ArrowDown' ? Math.min(ordinate.length - 1, i + 1) : Math.max(0, i - 1)
        seleziona(ordinate[j].chiave, false)
        scorriA(ordinate[j].chiave)
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [ordinate, selezionata, seleziona])

  const sostituisci = useCallback((aggiornata: VariabileConfig) => {
    setVariabili((prev) => prev?.map((v) => (v.chiave === aggiornata.chiave ? aggiornata : v)) ?? prev)
  }, [])

  const salva = useCallback(
    async (v: VariabileConfig, valore: string): Promise<VariabileConfig | null> => {
      setInSalvataggio(v.chiave)
      try {
        const aggiornata = await configAdminService.aggiorna(v.chiave, valore)
        sostituisci(aggiornata)
        return aggiornata
      } catch (e) {
        toast.error(e instanceof Error && e.message ? e.message : 'Salvataggio non riuscito')
        return null
      } finally {
        setInSalvataggio(null)
      }
    },
    [sostituisci],
  )

  const interruttore = useCallback(
    async (v: VariabileConfig, acceso: boolean) => {
      const precedente = v.valore ?? ''
      const aggiornata = await salva(v, valoreBooleano(v.valore, acceso))
      if (!aggiornata) return
      toast.success(`${v.chiave} ${acceso ? 'acceso' : 'spento'}`, {
        action: {
          label: 'Annulla',
          onClick: () => {
            void salva(aggiornata, precedente).then((r) => {
              if (r) toast(`${v.chiave} ripristinato`)
            })
          },
        },
      })
    },
    [salva],
  )

  const impostaBozza = useCallback((chiave: string, valore: string | undefined) => {
    setBozze((prev) => {
      if (valore === undefined) {
        if (!(chiave in prev)) return prev
        const next = { ...prev }
        delete next[chiave]
        return next
      }
      return { ...prev, [chiave]: valore }
    })
  }, [])

  const interruttori = useMemo(() => elenco.filter((v) => v.tipo === 'BOOLEANO' && !v.segreta), [elenco])
  const accesi = interruttori.filter((v) => isAcceso(v.valore)).length
  const segrete = elenco.filter((v) => v.segreta)
  const inutilizzate = elenco.filter((v) => avvisiConfig(v).inutilizzata).length
  const nGruppi = CATEGORIE_CONFIG.filter((c) => elenco.some((v) => categoriaConfig(v.chiave).id === c.id)).length
  const nBozze = Object.keys(bozze).length
  const oggiLabel = new Date().toLocaleDateString('it-IT', { weekday: 'long', day: 'numeric', month: 'long' })
  const kpi = (n: number) => (caricamento && !variabili ? <Loader2 className="h-7 w-7 animate-spin" /> : n)

  return (
    <div data-vl="" data-vl-page="configurazione" className="mx-auto w-full max-w-[1500px] min-w-0 space-y-4 sm:space-y-6">
      <div className="vl-desktop-only">
        <LuxHero
          ariaLabel="Configurazione"
          eyebrow={`Amministrazione · ${oggiLabel}`}
          title="Configurazione"
          subtitle="Le variabili che governano job, integrazioni, prompt e messaggi: cosa fa ognuna e il suo valore"
          actions={
            <button type="button" className="vl-ghost-btn" onClick={() => void carica()} disabled={caricamento}>
              <RefreshCw className={caricamento ? 'size-4 animate-spin' : 'size-4'} aria-hidden /> Aggiorna
            </button>
          }
        >
          <div className="vl-kpis">
            <LuxKpi icon={<SlidersHorizontal />} label="Variabili" value={kpi(elenco.length)} foot={`${nGruppi} gruppi`} />
            <LuxKpi
              highlight
              icon={<ToggleRight />}
              label="Interruttori accesi"
              value={kpi(accesi)}
              foot={`su ${interruttori.length} interruttori`}
              progress={interruttori.length ? (accesi / interruttori.length) * 100 : undefined}
            />
            <LuxKpi icon={<KeyRound />} label="Segrete" value={kpi(segrete.length)} foot={`${segrete.filter((v) => !v.impostata).length} vuote`} />
            <LuxKpi
              icon={nBozze ? <MousePointerClick /> : <TriangleAlert />}
              label={nBozze ? 'Da salvare' : 'Non più usate'}
              value={kpi(nBozze || inutilizzate)}
              foot={nBozze ? 'modifiche in bozza' : 'il codice non le legge più'}
            />
          </div>
        </LuxHero>
      </div>

      {errore ? (
        <div
          className="flex items-center gap-3 rounded-xl border border-rose-200 bg-rose-50 p-3 text-sm text-rose-900 dark:border-rose-400/30 dark:bg-rose-400/10 dark:text-rose-100"
          role="alert"
        >
          <AlertTriangle className="size-4 shrink-0" />
          <div className="flex-1">{errore}</div>
          <button type="button" className="font-semibold underline" onClick={() => void carica()}>
            Riprova
          </button>
        </div>
      ) : null}

      {caricamento && !variabili ? (
        <div className="vl-cf-note">
          <Loader2 className="size-5 animate-spin" /> Carico le variabili…
        </div>
      ) : variabili ? (
        <div className="vl-cf-console" data-vista={vistaMobile}>
          <div className="vl-cf-col-list">
            <ConfigLista
              ref={searchRef}
              gruppi={gruppi}
              selezionata={selezionata}
              onSeleziona={seleziona}
              onInterruttore={(v) => void interruttore(v, !isAcceso(v.valore))}
              inSalvataggio={inSalvataggio}
              bozze={bozze}
              query={query}
              onQuery={setQuery}
              parole={parole}
              filtro={filtro}
              onFiltro={setFiltro}
              conteggiFiltri={conteggiFiltri}
              categoria={categoria}
              onCategoria={setCategoria}
              conteggiCategorie={conteggiCategorie}
              totaleFiltrate={filtrate.length}
            />
          </div>
          <div className="vl-cf-col-detail">
            {variabile ? (
              <ConfigDettaglio
                variabile={variabile}
                chiavi={chiavi}
                bozza={bozze[variabile.chiave]}
                onBozza={(valore) => impostaBozza(variabile.chiave, valore)}
                onSalva={async (valore) => {
                  const ok = await salva(variabile, valore)
                  if (ok) toast.success(`${variabile.chiave} salvata`)
                  return ok != null
                }}
                onInterruttore={(v, acceso) => void interruttore(v, acceso)}
                salvando={inSalvataggio === variabile.chiave}
                onApri={apri}
                onIndietro={() => setVistaMobile('lista')}
              />
            ) : (
              <div className="vl-cf-detail">
                <div className="vl-cf-empty">
                  <SlidersHorizontal aria-hidden />
                  <strong>Nessuna variabile</strong>
                  Cambia ricerca o filtri per trovarne una.
                </div>
              </div>
            )}
          </div>
        </div>
      ) : null}
    </div>
  )
}
