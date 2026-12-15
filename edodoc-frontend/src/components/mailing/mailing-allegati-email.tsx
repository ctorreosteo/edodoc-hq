import { useEffect, useRef, useState } from 'react'
import { Download, Loader2, Paperclip, Plus, X } from 'lucide-react'
import { toast } from '@/lib/toast'
import { mailingService, messaggioErroreMailing, type MailingAllegatoEmail } from '@/services/mailing-service'

/** Gmail accetta messaggi fino a 25 MB e gli allegati crescono di un terzo nella codifica: 15 MB in tutto, 5 file. */
const MAX_TOTALE = 15 * 1024 * 1024
const MAX_FILE = 5

function dimensione(byte: number): string {
  if (byte < 1024 * 1024) return `${Math.max(1, Math.round(byte / 1024))} KB`
  return `${(byte / (1024 * 1024)).toFixed(1).replace('.', ',')} MB`
}

/**
 * Allegati di un'email di automazione: partono con ogni invio di quell'email e con le prove dall'editor.
 * Si salvano subito (caricamento ed eliminazione), indipendentemente dal salvataggio del contenuto.
 */
export function AllegatiEmail({ automazioneId, emailId, compatto }: { automazioneId: number; emailId: number; compatto?: boolean }) {
  const [allegati, setAllegati] = useState<MailingAllegatoEmail[] | null>(null)
  const [inCorso, setInCorso] = useState(false)
  const input = useRef<HTMLInputElement>(null)

  useEffect(() => {
    let vivo = true
    mailingService
      .allegatiEmail(automazioneId, emailId)
      .then((a) => vivo && setAllegati(a))
      .catch(() => vivo && setAllegati([]))
    return () => {
      vivo = false
    }
  }, [automazioneId, emailId])

  const totale = (allegati ?? []).reduce((s, a) => s + a.dimensione, 0)

  const carica = async (file: File) => {
    if ((allegati?.length ?? 0) >= MAX_FILE) return toast.error(`Al massimo ${MAX_FILE} allegati per email`)
    if (totale + file.size > MAX_TOTALE) return toast.error('Gli allegati di un’email possono pesare al massimo 15 MB in tutto')
    setInCorso(true)
    try {
      setAllegati(await mailingService.caricaAllegatoEmail(automazioneId, emailId, file))
      toast.success(`${file.name} allegato`)
    } catch (e) {
      toast.error(messaggioErroreMailing(e))
    } finally {
      setInCorso(false)
    }
  }

  const elimina = async (a: MailingAllegatoEmail) => {
    setInCorso(true)
    try {
      setAllegati(await mailingService.eliminaAllegatoEmail(automazioneId, emailId, a.id))
    } catch (e) {
      toast.error(messaggioErroreMailing(e))
    } finally {
      setInCorso(false)
    }
  }

  const scarica = async (a: MailingAllegatoEmail) => {
    try {
      const blob = await mailingService.scaricaAllegatoEmail(automazioneId, emailId, a.id)
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = a.nome
      link.click()
      setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (e) {
      toast.error(messaggioErroreMailing(e))
    }
  }

  return (
    <div className="ml-allegati" data-compatto={compatto || undefined}>
      <span className="ml-etichetta">
        <Paperclip className="size-3.5" aria-hidden /> Allegati
      </span>
      {allegati === null ? (
        <Loader2 className="size-3.5 animate-spin" aria-label="Carico gli allegati" />
      ) : (
        <>
          {allegati.map((a) => (
            <span key={a.id} className="ml-allegato">
              <button type="button" className="ml-allegato-nome" onClick={() => void scarica(a)} title={`Scarica ${a.nome}`}>
                <Download className="size-3" aria-hidden />
                {a.nome}
              </button>
              <small>{dimensione(a.dimensione)}</small>
              <button type="button" className="ml-allegato-via" onClick={() => void elimina(a)} disabled={inCorso} aria-label={`Togli ${a.nome}`}>
                <X className="size-3" aria-hidden />
              </button>
            </span>
          ))}
          {allegati.length < MAX_FILE ? (
            <button type="button" className="ml-btn ml-btn--ghost ml-allegati-aggiungi" onClick={() => input.current?.click()} disabled={inCorso}>
              {inCorso ? <Loader2 className="size-3.5 animate-spin" aria-hidden /> : <Plus className="size-3.5" aria-hidden />}
              {allegati.length ? 'Aggiungi' : 'Aggiungi un allegato'}
            </button>
          ) : null}
          <input
            ref={input}
            type="file"
            hidden
            onChange={(e) => {
              const f = e.target.files?.[0]
              e.target.value = ''
              if (f) void carica(f)
            }}
          />
        </>
      )}
    </div>
  )
}
