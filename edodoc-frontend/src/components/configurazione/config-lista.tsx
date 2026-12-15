import { forwardRef, type ReactNode } from 'react'
import { Layers, Search, X } from 'lucide-react'
import { cn } from '@/lib/utils'
import type { VariabileConfig } from '@/services/config-admin-service'
import { CATEGORIE_CONFIG, avvisiConfig, isAcceso, primaFrase, type CategoriaConfig } from '@/lib/config-categorie'

/*
  Elenco delle variabili della pagina Configurazione: ricerca, filtri, gruppi e righe.
  Gli interruttori si cambiano dalla riga; il clic sul resto apre il dettaglio.
*/

export type FiltroConfig = 'tutte' | 'interruttori' | 'accesi' | 'spenti' | 'segrete'

export const FILTRI_CONFIG: { id: FiltroConfig; etichetta: string }[] = [
  { id: 'tutte', etichetta: 'Tutte' },
  { id: 'interruttori', etichetta: 'Interrutt.' },
  { id: 'accesi', etichetta: 'Accesi' },
  { id: 'spenti', etichetta: 'Spenti' },
  { id: 'segrete', etichetta: 'Segrete' },
]

/** Evidenzia nel testo le parole cercate. */
function evidenzia(testo: string, parole: string[]): ReactNode {
  if (parole.length === 0) return testo
  const escaped = parole.map((p) => p.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')).filter(Boolean)
  if (escaped.length === 0) return testo
  const re = new RegExp(`(${escaped.join('|')})`, 'gi')
  return testo.split(re).map((pezzo, i) => (i % 2 === 1 ? <mark key={i}>{pezzo}</mark> : pezzo))
}

function valoreBreve(v: VariabileConfig): string {
  if (v.segreta) return v.impostata ? '••••••' : 'vuoto'
  const t = (v.valore ?? '').replace(/\s+/g, ' ').trim()
  if (!t) return 'vuoto'
  if (v.tipo === 'JSON') return 'JSON'
  if (v.tipo === 'TESTO_LUNGO') return `${v.lunghezza.toLocaleString('it-IT')} car.`
  return t
}

export interface ConfigListaProps {
  gruppi: { cat: CategoriaConfig; righe: VariabileConfig[] }[]
  selezionata: string | null
  onSeleziona: (chiave: string) => void
  onInterruttore: (v: VariabileConfig) => void
  inSalvataggio: string | null
  bozze: Record<string, string>
  query: string
  onQuery: (q: string) => void
  parole: string[]
  filtro: FiltroConfig
  onFiltro: (f: FiltroConfig) => void
  conteggiFiltri: Record<FiltroConfig, number>
  categoria: string
  onCategoria: (c: string) => void
  conteggiCategorie: Map<string, number>
  totaleFiltrate: number
}

export const ConfigLista = forwardRef<HTMLInputElement, ConfigListaProps>(function ConfigLista(
  {
    gruppi,
    selezionata,
    onSeleziona,
    onInterruttore,
    inSalvataggio,
    bozze,
    query,
    onQuery,
    parole,
    filtro,
    onFiltro,
    conteggiFiltri,
    categoria,
    onCategoria,
    conteggiCategorie,
    totaleFiltrate,
  },
  searchRef,
) {
  return (
    <section className="vl-cf-list" aria-label="Variabili di configurazione">
      <div className="vl-cf-list-head">
        <label className="vl-cf-search">
          <Search className="size-4 shrink-0" aria-hidden />
          <input
            ref={searchRef}
            type="search"
            value={query}
            onChange={(e) => onQuery(e.target.value)}
            placeholder="Cerca nome, spiegazione o valore"
            aria-label="Cerca variabili"
            autoComplete="off"
            spellCheck={false}
          />
          {query ? (
            <button type="button" className="vl-cf-search-clear" onClick={() => onQuery('')} aria-label="Svuota ricerca">
              <X className="size-3.5" />
            </button>
          ) : (
            <kbd className="max-sm:hidden">/</kbd>
          )}
        </label>

        <div className="vl-cf-seg" role="tablist" aria-label="Filtra per tipo">
          {FILTRI_CONFIG.map((f) => (
            <button
              key={f.id}
              type="button"
              role="tab"
              aria-selected={filtro === f.id}
              className={cn(filtro === f.id && 'is-active')}
              onClick={() => onFiltro(f.id)}
            >
              {f.etichetta}
              <span>{conteggiFiltri[f.id]}</span>
            </button>
          ))}
        </div>

        <div className="vl-cf-groups" aria-label="Gruppi">
          <button type="button" className={cn('vl-cf-group-chip', categoria === 'tutte' && 'is-active')} onClick={() => onCategoria('tutte')}>
            <Layers aria-hidden /> Tutti
          </button>
          {CATEGORIE_CONFIG.filter((c) => conteggiCategorie.has(c.id)).map((c) => {
            const Icona = c.icona
            return (
              <button
                key={c.id}
                type="button"
                className={cn('vl-cf-group-chip', categoria === c.id && 'is-active')}
                onClick={() => onCategoria(categoria === c.id ? 'tutte' : c.id)}
              >
                <Icona aria-hidden /> {c.etichetta} <em>{conteggiCategorie.get(c.id)}</em>
              </button>
            )
          })}
        </div>
      </div>

      <div className="vl-cf-list-body">
        {totaleFiltrate === 0 ? (
          <div className="vl-cf-note">Nessuna variabile corrisponde.</div>
        ) : (
          gruppi.map(({ cat, righe }) => {
            const Icona = cat.icona
            return (
              <div key={cat.id} className="vl-cf-group" role="group" aria-label={cat.etichetta}>
                <div className="vl-cf-group-title">
                  <Icona aria-hidden />
                  <span>{cat.etichetta}</span>
                  <span>{righe.length}</span>
                </div>
                {cat.nota && categoria === cat.id ? <p className="vl-cf-group-note">{cat.nota}</p> : null}
                {righe.map((v) => {
                  const acceso = isAcceso(v.valore)
                  const { inutilizzata } = avvisiConfig(v)
                  const bozza = bozze[v.chiave] !== undefined
                  return (
                    <div
                      key={v.chiave}
                      role="button"
                      tabIndex={0}
                      data-chiave={v.chiave}
                      aria-current={selezionata === v.chiave ? 'true' : undefined}
                      className={cn('vl-cf-row', selezionata === v.chiave && 'is-active', inutilizzata && 'is-inutilizzata')}
                      onClick={() => onSeleziona(v.chiave)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' || e.key === ' ') {
                          e.preventDefault()
                          onSeleziona(v.chiave)
                        }
                      }}
                    >
                      <div className="vl-cf-row-main">
                        <div className="vl-cf-row-key">
                          <span>{evidenzia(v.chiave, parole)}</span>
                          {bozza ? <span className="vl-cf-dot" data-tone="warn" title="Modifica non salvata" /> : null}
                        </div>
                        <div className="vl-cf-row-sub">{primaFrase(v.descrizione) || 'Nessuna descrizione'}</div>
                      </div>
                      {v.tipo === 'BOOLEANO' && !v.segreta ? (
                        <button
                          type="button"
                          role="switch"
                          aria-checked={acceso}
                          aria-label={`${v.chiave}: ${acceso ? 'acceso' : 'spento'}`}
                          className="vl-cf-switch"
                          disabled={inSalvataggio === v.chiave}
                          onClick={(e) => {
                            e.stopPropagation()
                            onInterruttore(v)
                          }}
                          onKeyDown={(e) => e.stopPropagation()}
                        />
                      ) : (
                        <span className="vl-cf-row-value">{valoreBreve(v)}</span>
                      )}
                    </div>
                  )
                })}
              </div>
            )
          })
        )}
      </div>
    </section>
  )
})
