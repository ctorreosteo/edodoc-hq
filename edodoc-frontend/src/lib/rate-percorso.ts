import { addMonths, format, parseISO } from "date-fns"
import type { RataSuMisura } from "@/types"

/*
  Prezzo e rate su misura di un acquisto. Tutto in centesimi, così la somma delle rate torna sempre al totale:
  dividendo, gli spiccioli che avanzano vanno sull'ultima rata.
*/

const centesimi = (euro: number) => Math.round(euro * 100)

export const totaleRate = (rate: RataSuMisura[]) => rate.reduce((s, r) => s + centesimi(r.importo || 0), 0) / 100

/** `numero` rate uguali (l'ultima prende il resto), la prima a `inizio` e poi ogni `ogniMesi` mesi. */
export function dividi(totale: number, numero: number, inizio: string, ogniMesi: number): RataSuMisura[] {
  const n = Math.max(1, Math.min(24, Math.round(numero) || 1))
  const tot = Math.max(0, centesimi(totale))
  const base = Math.floor(tot / n)
  return Array.from({ length: n }, (_, i) => ({
    importo: (i === n - 1 ? tot - base * (n - 1) : base) / 100,
    scadenza: format(addMonths(parseISO(inizio), i * ogniMesi), "yyyy-MM-dd"),
  }))
}

/** Mesi fra le prime due scadenze (per riproporre la stessa cadenza cambiando il numero di rate). */
export function cadenzaMesi(rate: RataSuMisura[], predefinita: number): number {
  if (rate.length < 2) return predefinita
  const a = parseISO(rate[0].scadenza)
  const b = parseISO(rate[1].scadenza)
  const mesi = (b.getFullYear() - a.getFullYear()) * 12 + b.getMonth() - a.getMonth()
  return mesi > 0 ? mesi : predefinita
}

/** Le rate sono quelle del listino? (stesso numero, importi e scadenze) */
export const ugualiAlListino = (rate: RataSuMisura[], listino: RataSuMisura[]) =>
  rate.length === listino.length && rate.every((r, i) => centesimi(r.importo) === centesimi(listino[i].importo) && r.scadenza === listino[i].scadenza)

/** Errore da mostrare prima di salvare, oppure null. */
export function erroreRate(rate: RataSuMisura[]): string | null {
  if (!rate.length) return "Serve almeno una rata"
  if (rate.some((r) => !(r.importo > 0))) return "Ogni rata deve essere più di zero"
  if (rate.some((r) => !r.scadenza)) return "Ogni rata deve avere una scadenza"
  return null
}
