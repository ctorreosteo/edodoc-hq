import { api } from "./api-client"

/** Pagina Configurazione: tutte le variabili della tabella config del backend. */

export type TipoConfig = "BOOLEANO" | "NUMERO" | "JSON" | "TESTO_LUNGO" | "TESTO"

export interface VariabileConfig {
  id: number
  chiave: string
  /** null per le variabili segrete: il valore non si legge, si può solo sostituire. */
  valore: string | null
  descrizione: string | null
  segreta: boolean
  impostata: boolean
  lunghezza: number
  tipo: TipoConfig
  /** Scritta dal sistema (es. l'ultima sincronizzazione o la chiave del sigillo): si legge e basta. */
  bloccata: boolean
}

export const configAdminService = {
  elenco: () => api.get<VariabileConfig[]>("/admin/config"),
  aggiorna: (chiave: string, valore: string) => api.put<VariabileConfig>(`/admin/config/${encodeURIComponent(chiave)}`, { valore }),
}
