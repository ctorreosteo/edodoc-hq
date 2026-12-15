import type { LucideIcon } from 'lucide-react'
import {
  CalendarCheck2,
  Clapperboard,
  Cloud,
  FileSignature,
  Landmark,
  Mail,
  Megaphone,
  MessageSquareText,
  Settings2,
  Smartphone,
  Sparkles,
  Tags,
  Timer,
} from 'lucide-react'
import type { TipoConfig, VariabileConfig } from '@/services/config-admin-service'

/*
  Pagina Configurazione: in quale gruppo cade una variabile, dal prefisso della chiave.
  L'ordine conta: vince il primo gruppo con un prefisso che corrisponde.
*/

export interface CategoriaConfig {
  id: string
  etichetta: string
  prefissi: string[]
  icona: LucideIcon
  /** Spiegazione comune a tutte le variabili del gruppo, mostrata sotto il titolo. */
  nota?: string
}

export const CATEGORIE_CONFIG: CategoriaConfig[] = [
  { id: 'job', icona: Timer, etichetta: 'Job pianificati', prefissi: ['JOB_'] },
  { id: 'mailing', icona: Mail, etichetta: 'Email Marketing', prefissi: ['MAILING_'] },
  {
    id: 'messaggi',
    icona: MessageSquareText,
    etichetta: 'Testi delle email',
    prefissi: ['EMAIL_', 'MESSAGGIO_', 'SOLLECITO_', 'RICHIESTA_', 'INVIO_'],
    nota: 'Modelli proposti nei popup di invio: si possono cambiare anche al momento, prima di spedire.',
  },
  { id: 'ai', icona: Sparkles, etichetta: 'Prompt e AI', prefissi: ['AI_'] },
  { id: 'discovery', icona: CalendarCheck2, etichetta: 'Discovery call e prenotazioni', prefissi: ['CONOSCITIVA_', 'LEAD_'] },
  { id: 'listino', icona: Tags, etichetta: 'Listino e percorsi', prefissi: ['LISTINO_', 'PERCORSO_', 'VISITA_', 'CHECK_', 'PAZIENTE_'] },
  { id: 'firma', icona: FileSignature, etichetta: 'Accettazione e documenti', prefissi: ['ACCETTAZIONE_', 'MODULO_', 'INFORMATIVA_', 'FORNITORI_'] },
  { id: 'finanza', icona: Landmark, etichetta: 'Fatture e fisco', prefissi: ['FATTURA_', 'EMITTENTE_', 'FISCO_', 'TESSERA_'] },
  { id: 'google', icona: Cloud, etichetta: 'Google', prefissi: ['GOOGLE_'] },
  { id: 'video', icona: Clapperboard, etichetta: 'Video', prefissi: ['CLOUDFLARE_', 'VIDEO_'] },
  { id: 'social', icona: Megaphone, etichetta: 'Social e YouTube', prefissi: ['SOCIAL_', 'PLANNER_', 'META_', 'YOUTUBE_'] },
  { id: 'app', icona: Smartphone, etichetta: 'App e notifiche', prefissi: ['PUSH_', 'APP_'] },
  { id: 'altro', icona: Settings2, etichetta: 'Altro', prefissi: [] },
]

export function categoriaConfig(chiave: string): CategoriaConfig {
  const c = chiave.toUpperCase()
  return CATEGORIE_CONFIG.find((cat) => cat.prefissi.some((p) => c.startsWith(p))) ?? CATEGORIE_CONFIG[CATEGORIE_CONFIG.length - 1]
}

/** Un interruttore TRUE/FALSE si riscrive con le stesse maiuscole che aveva ("true" resta minuscolo). */
export function valoreBooleano(attuale: string | null, acceso: boolean): string {
  const minuscolo = attuale != null && attuale.trim() !== '' && attuale.trim() === attuale.trim().toLowerCase()
  const v = acceso ? 'TRUE' : 'FALSE'
  return minuscolo ? v.toLowerCase() : v
}

export const isAcceso = (valore: string | null) => (valore ?? '').trim().toLowerCase() === 'true'

export const ETICHETTA_TIPO: Record<TipoConfig, string> = {
  BOOLEANO: 'Interruttore',
  NUMERO: 'Numero',
  JSON: 'JSON',
  TESTO_LUNGO: 'Testo lungo',
  TESTO: 'Testo',
}

/** Prima frase della descrizione: il riassunto mostrato nell'elenco. */
export function primaFrase(descrizione: string | null): string {
  const d = (descrizione ?? '').trim()
  if (!d) return ''
  const m = d.match(/^(.+?[.!?])(\s|$)/)
  return m ? m[1] : d
}

/** Avvisi che la descrizione dichiara: variabile non più usata, o scritta dal sistema. */
export function avvisiConfig(v: Pick<VariabileConfig, 'descrizione'>) {
  const d = (v.descrizione ?? '').toLowerCase()
  return {
    inutilizzata: /non più letta|non la legge più|chiave obsoleta|non più usata/.test(d),
    scrittaDalSistema: /non (va|vanno) toccat|non toccar|scritt[oa] dal (sistema|job|gestionale)|solo lettura|non modificar(la|e) a mano/.test(d),
  }
}
