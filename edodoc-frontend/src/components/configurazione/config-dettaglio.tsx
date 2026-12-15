import { useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  AlertTriangle,
  ArrowLeft,
  Bot,
  Check,
  CircleDashed,
  Copy,
  Eye,
  EyeOff,
  KeyRound,
  Loader2,
  MousePointerClick,
  RotateCcw,
  WandSparkles,
} from 'lucide-react'
import { toast } from '@/lib/toast'
import { Checkbox } from '@/components/ui/checkbox'
import { cn } from '@/lib/utils'
import type { VariabileConfig } from '@/services/config-admin-service'
import { ETICHETTA_TIPO, avvisiConfig, categoriaConfig, isAcceso, valoreBooleano } from '@/lib/config-categorie'

/*
  Dettaglio di una variabile: spiegazione completa (le altre variabili citate sono link), editor adatto al tipo,
  barra di salvataggio con stato e ⌘/Ctrl+Invio. Le variabili scritte dal sistema si leggono e basta.
  La bozza vive nella pagina: cambiando variabile non si perde e la riga la segnala.
*/

function erroreJson(testo: string): string | null {
  if (testo.trim() === '') return null
  try {
    JSON.parse(testo)
    return null
  } catch (e) {
    return e instanceof Error ? e.message : 'JSON non valido'
  }
}

/** La descrizione con le chiavi citate (es. MAILING_INVIO_ENABLED) cliccabili. */
function DescrizioneConLink({ testo, chiavi, onApri }: { testo: string; chiavi: Set<string>; onApri: (k: string) => void }) {
  const parti: ReactNode[] = []
  const re = /\b[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+\b/g
  let ultimo = 0
  for (const m of testo.matchAll(re)) {
    const k = m[0]
    const i = m.index ?? 0
    if (i > ultimo) parti.push(testo.slice(ultimo, i))
    parti.push(
      chiavi.has(k) ? (
        <button key={`${k}-${i}`} type="button" className="vl-cf-link vl-cf-mono" onClick={() => onApri(k)}>
          {k}
        </button>
      ) : (
        <code key={`${k}-${i}`}>{k}</code>
      ),
    )
    ultimo = i + k.length
  }
  if (ultimo < testo.length) parti.push(testo.slice(ultimo))
  return <>{parti}</>
}

export interface ConfigDettaglioProps {
  variabile: VariabileConfig
  chiavi: Set<string>
  bozza: string | undefined
  onBozza: (valore: string | undefined) => void
  onSalva: (valore: string) => Promise<boolean>
  onInterruttore: (v: VariabileConfig, acceso: boolean) => void
  salvando: boolean
  onApri: (chiave: string) => void
  onIndietro: () => void
}

export function ConfigDettaglio({
  variabile: v,
  chiavi,
  bozza,
  onBozza,
  onSalva,
  onInterruttore,
  salvando,
  onApri,
  onIndietro,
}: ConfigDettaglioProps) {
  const cat = categoriaConfig(v.chiave)
  const IconaCat = cat.icona
  const avvisi = avvisiConfig(v)
  const inutilizzata = avvisi.inutilizzata
  const scrittaDalSistema = avvisi.scrittaDalSistema || v.bloccata
  const [mostra, setMostra] = useState(false)
  const [svuota, setSvuota] = useState(false)

  useEffect(() => {
    setMostra(false)
    setSvuota(false)
  }, [v.chiave])

  const originale = v.segreta ? '' : v.valore ?? ''
  const testo = bozza ?? originale
  const tipo = v.tipo
  const errJson = useMemo(() => (tipo === 'JSON' ? erroreJson(testo) : null), [tipo, testo])
  const erroreNumero = tipo === 'NUMERO' && testo.trim() !== '' && !/^-?\d+([.,]\d+)?$/.test(testo.trim())
  const nuovoValore = v.segreta && svuota ? '' : testo
  const cambiato = v.segreta ? svuota || testo !== '' : testo !== originale
  const puoSalvare = cambiato && !errJson && !erroreNumero && !salvando

  const imposta = (t: string) => onBozza(!v.segreta && t === originale ? undefined : t === '' && v.segreta ? undefined : t)

  const salva = async () => {
    if (!puoSalvare) return
    const ok = await onSalva(nuovoValore)
    if (ok) {
      onBozza(undefined)
      setSvuota(false)
    }
  }

  const annulla = () => {
    onBozza(undefined)
    setSvuota(false)
  }

  const onTastiEditor = (e: React.KeyboardEvent) => {
    if ((e.metaKey || e.ctrlKey) && e.key === 'Enter') {
      e.preventDefault()
      void salva()
    }
  }

  const copia = async () => {
    try {
      await navigator.clipboard.writeText(v.chiave)
      toast.success('Nome copiato')
    } catch {
      toast.error('Copia non riuscita')
    }
  }

  const righeEditor = Math.min(28, Math.max(8, testo.split('\n').length + 1))
  const acceso = isAcceso(v.valore)
  const mostraSavebar = !v.bloccata && (tipo !== 'BOOLEANO' || v.segreta)

  return (
    <article className="vl-cf-detail" aria-label={`Dettaglio ${v.chiave}`} key={v.chiave}>
      <button type="button" className="vl-cf-back" onClick={onIndietro}>
        <ArrowLeft className="size-4" /> Tutte le variabili
      </button>

      <header>
        <div className="vl-cf-eyebrow">
          <IconaCat aria-hidden /> {cat.etichetta}
        </div>
        <div className="vl-cf-title-row">
          <h2 className="vl-cf-title">{v.chiave}</h2>
          <button type="button" className="vl-cf-icon-btn" onClick={() => void copia()} aria-label="Copia il nome" title="Copia il nome">
            <Copy className="size-4" />
          </button>
        </div>
        <div className="vl-cf-chips">
          {v.segreta ? (
            <span className="vl-cf-chip" data-tone="warn"><KeyRound aria-hidden /> Segreta</span>
          ) : (
            <span className="vl-cf-chip" data-tone="info">{ETICHETTA_TIPO[tipo]}</span>
          )}
          {tipo === 'BOOLEANO' && !v.segreta ? (
            <span className="vl-cf-chip" data-tone={acceso ? 'ok' : 'muted'}>
              <span className="vl-cf-dot" /> {acceso ? 'Acceso' : 'Spento'}
            </span>
          ) : null}
          {!v.impostata ? <span className="vl-cf-chip" data-tone="muted"><CircleDashed aria-hidden /> Vuota</span> : null}
          {inutilizzata ? <span className="vl-cf-chip" data-tone="danger"><AlertTriangle aria-hidden /> Non più usata</span> : null}
          {scrittaDalSistema ? <span className="vl-cf-chip" data-tone="violet"><Bot aria-hidden /> Gestita dal sistema</span> : null}
          {v.impostata && !v.segreta && tipo !== 'BOOLEANO' ? (
            <span className="vl-cf-chip" data-tone="muted">{v.lunghezza.toLocaleString('it-IT')} caratteri</span>
          ) : null}
        </div>
      </header>

      <div>
        <div className="vl-cf-section-title">Cosa fa</div>
        <p className="vl-cf-desc">
          {v.descrizione?.trim() ? (
            <DescrizioneConLink testo={v.descrizione.trim()} chiavi={chiavi} onApri={onApri} />
          ) : (
            'Nessuna descrizione.'
          )}
        </p>
      </div>

      <div>
        <div className="vl-cf-section-title">
          <span>{v.segreta ? 'Valore segreto' : 'Valore'}</span>
          {tipo === 'JSON' && !v.segreta ? (
            <button
              type="button"
              className="vl-cf-btn is-small"
              onClick={() => {
                try {
                  imposta(JSON.stringify(JSON.parse(testo), null, 2))
                } catch {
                  /* errore già mostrato */
                }
              }}
              disabled={!!errJson || testo.trim() === ''}
            >
              <WandSparkles className="size-3.5" aria-hidden /> Formatta
            </button>
          ) : null}
        </div>

        {v.segreta ? (
          <div className="space-y-3">
            <div className="vl-cf-secret" data-tone={v.impostata ? 'ok' : 'muted'}>
              <KeyRound className="size-5 shrink-0" aria-hidden />
              <div>
                <strong>{v.impostata ? 'Impostato' : 'Vuoto'}</strong>
                Il valore non si mostra mai: puoi solo sostituirlo{v.impostata ? ' o svuotarlo' : ''}.
              </div>
              {v.impostata ? <span className="vl-cf-secret-dots max-sm:hidden">{'•'.repeat(Math.min(12, v.lunghezza))}</span> : null}
            </div>
            <div className="vl-cf-input-wrap">
              <input
                readOnly={v.bloccata}
                className="vl-cf-editor"
                type={mostra ? 'text' : 'password'}
                autoComplete="new-password"
                placeholder="Nuovo valore"
                value={bozza ?? ''}
                disabled={svuota}
                onChange={(e) => imposta(e.target.value)}
                onKeyDown={onTastiEditor}
                aria-label="Nuovo valore segreto"
              />
              <button type="button" className="vl-cf-icon-btn" onClick={() => setMostra((m) => !m)} aria-label={mostra ? 'Nascondi' : 'Mostra quello che scrivi'}>
                {mostra ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
              </button>
            </div>
            {v.impostata ? (
              <label className="vl-cf-check">
                <Checkbox checked={svuota} onCheckedChange={(c) => setSvuota(c === true)} /> Svuota il valore
              </label>
            ) : null}
          </div>
        ) : tipo === 'BOOLEANO' ? (
          <div className="vl-cf-big-toggle" role="group" aria-label="Stato">
            {[true, false].map((on) => (
              <button
                key={String(on)}
                type="button"
                data-tone={on ? 'ok' : 'muted'}
                aria-pressed={acceso === on}
                disabled={salvando || acceso === on || v.bloccata}
                onClick={() => onInterruttore(v, on)}
              >
                <span className="vl-cf-dot" />
                <span>
                  <strong>{on ? 'Acceso' : 'Spento'}</strong>
                  <small>{valoreBooleano(v.valore, on)}</small>
                </span>
                {salvando && acceso !== on ? <Loader2 className="ml-auto size-4 animate-spin" /> : acceso === on ? <Check className="ml-auto size-4" /> : null}
              </button>
            ))}
          </div>
        ) : tipo === 'NUMERO' || tipo === 'TESTO' ? (
          <>
            <input
              readOnly={v.bloccata}
              className="vl-cf-editor"
              value={testo}
              onChange={(e) => imposta(e.target.value)}
              onKeyDown={onTastiEditor}
              inputMode={tipo === 'NUMERO' ? 'decimal' : undefined}
              aria-invalid={erroreNumero}
              aria-label="Valore"
              spellCheck={false}
            />
            <div className="vl-cf-editor-meta">
              {erroreNumero ? <span data-tone="danger"><AlertTriangle className="size-3.5" /> Qui va un numero</span> : <span />}
              <span>{testo.length.toLocaleString('it-IT')} caratteri</span>
            </div>
          </>
        ) : (
          <>
            <textarea
              readOnly={v.bloccata}
              className={cn('vl-cf-editor', tipo === 'JSON' && 'is-code')}
              value={testo}
              rows={righeEditor}
              onChange={(e) => imposta(e.target.value)}
              onKeyDown={onTastiEditor}
              spellCheck={tipo !== 'JSON'}
              aria-invalid={!!errJson}
              aria-label="Valore"
            />
            <div className="vl-cf-editor-meta">
              {tipo === 'JSON' ? (
                errJson ? (
                  <span data-tone="danger"><AlertTriangle className="size-3.5" /> JSON non valido: {errJson}</span>
                ) : (
                  <span data-tone="ok"><Check className="size-3.5" /> JSON valido</span>
                )
              ) : (
                <span />
              )}
              <span>
                {testo.length.toLocaleString('it-IT')} caratteri · {testo.split('\n').length.toLocaleString('it-IT')} righe
              </span>
            </div>
          </>
        )}
      </div>

      {mostraSavebar ? (
        <div className="vl-cf-savebar">
          {cambiato ? (
            <span className="vl-cf-savebar-state" data-tone={errJson || erroreNumero ? 'danger' : 'warn'}>
              <span className="vl-cf-dot" /> {errJson || erroreNumero ? 'Da correggere prima di salvare' : svuota ? 'Verrà svuotato' : 'Modifica non salvata'}
            </span>
          ) : (
            <span className="vl-cf-savebar-state">
              <MousePointerClick className="size-3.5" aria-hidden /> Nessuna modifica
            </span>
          )}
          <div className="vl-cf-actions">
            <button type="button" className="vl-cf-btn" onClick={annulla} disabled={!cambiato || salvando}>
              <RotateCcw className="size-3.5" aria-hidden /> Annulla
            </button>
            <button type="button" className="vl-cf-btn is-primary" onClick={() => void salva()} disabled={!puoSalvare}>
              {salvando ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <Check className="size-4" aria-hidden />}
              Salva <kbd className="max-sm:hidden">⌘↵</kbd>
            </button>
          </div>
        </div>
      ) : null}
    </article>
  )
}
