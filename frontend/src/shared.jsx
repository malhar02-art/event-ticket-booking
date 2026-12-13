import { useEffect, useRef, useState } from 'react'
import { X } from 'lucide-react'

export const money = (amount) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 0,
    maximumFractionDigits: 2,
  }).format(amount)
export const time = (utc) => new Date(utc + 'Z')
export const when = (utc) =>
  time(utc).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })
export const started = (event) => time(event.startsAt) <= new Date()

export function artwork(category) {
  const match = [
    [/music|concert|jazz|live|dj/i, 'music'],
    [/sport|cricket|football|race/i, 'sports'],
    [/tech|conference|workshop|business/i, 'conference'],
    [/theat|comedy|play|drama/i, 'theatre'],
  ].find(([pattern]) => pattern.test(category))
  return '/' + (match?.[1] || 'festival') + '.jpg'
}

export function Modal({
  title,
  close,
  submit,
  confirm,
  children,
  danger,
  disabled,
}) {
  const ref = useRef(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  useEffect(() => {
    const dialog = ref.current
    if (dialog.showModal) dialog.showModal()
    else dialog.open = true
    return () => dialog.close?.()
  }, [])
  async function save(e) {
    e.preventDefault()
    if (busy) return
    setBusy(true)
    setError('')
    try {
      await submit(new FormData(e.currentTarget))
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }
  return (
    <dialog
      ref={ref}
      aria-labelledby="dialog-title"
      onCancel={(e) => {
        e.preventDefault()
        if (!busy) close()
      }}
    >
      <form onSubmit={save} className="grid gap-5">
        <div className="flex items-center justify-between">
          <h2 id="dialog-title">{title}</h2>
          <button
            type="button"
            aria-label="Close"
            disabled={busy}
            onClick={close}
          >
            <X />
          </button>
        </div>
        {children}
        {error && <p role="alert">{error}</p>}
        <button
          className={danger ? 'danger' : 'primary'}
          disabled={busy || disabled}
        >
          {busy ? 'Please wait…' : confirm}
        </button>
      </form>
    </dialog>
  )
}
