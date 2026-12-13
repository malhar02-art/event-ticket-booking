import { useEffect, useState } from 'react'
import {
  CalendarDays,
  CheckCircle,
  Compass,
  LogOut,
  MapPin,
  Minus,
  Plus,
  Search,
  SlidersHorizontal,
  Ticket,
  X,
} from 'lucide-react'
import Admin from './Admin'
import { api } from './api'
import { artwork, money, Modal, started, time, when } from './shared'

function SearchForm({ query, search }) {
  const [open, setOpen] = useState(false)
  function apply(e) {
    e.preventDefault()
    const params = new URLSearchParams()
    for (const [key, value] of new FormData(e.currentTarget)) {
      if (value.trim()) params.set(key, value.trim())
    }
    search(params.toString())
  }
  return (
    <form onSubmit={apply} className="search-panel">
      <div className="search-row">
        <div className="field">
          <Search />
          <input
            aria-label="Search events"
            type="search"
            placeholder="Search by event name"
            name="name"
          />
        </div>
        <button
          type="button"
          className="secondary"
          aria-expanded={open}
          onClick={() => setOpen(!open)}
        >
          <SlidersHorizontal size={17} /> Filters
        </button>
        <button className="primary">Search</button>
      </div>
      <div hidden={!open}>
        <div className="grid grid-cols-2 lg:grid-cols-6 gap-3 pt-5">
          <label>
            Venue
            <input name="venue" placeholder="Any venue" />
          </label>
          <label>
            Category
            <input name="category" placeholder="Any category" />
          </label>
          <label>
            From
            <input type="date" name="from" />
          </label>
          <label>
            To
            <input type="date" name="to" />
          </label>
          <label>
            Min price
            <input
              type="number"
              name="minPrice"
              min="0"
              step=".01"
              placeholder="₹0"
            />
          </label>
          <label>
            Max price
            <input
              type="number"
              name="maxPrice"
              min="0"
              step=".01"
              placeholder="No limit"
            />
          </label>
        </div>
        <small className="muted">
          Date filters use UTC. Event times are shown in your local time.
        </small>
      </div>
      {(query || open) && (
        <button
          type="reset"
          className="link mt-3 block text-sm"
          onClick={() => {
            setOpen(false)
            search('')
          }}
        >
          Clear filters
        </button>
      )}
    </form>
  )
}

function EventCard({ event, book }) {
  const date = time(event.startsAt)
  const unavailable = started(event)
    ? 'Started'
    : event.availableSeats === 0
      ? 'Sold out'
      : ''
  return (
    <article className="card">
      <div
        className="cover"
        style={{ backgroundImage: 'url(' + artwork(event.category) + ')' }}
      >
        <div className="date">
          {date.toLocaleString('en', { month: 'short' })}
          <strong>{date.getDate()}</strong>
        </div>
      </div>
      <div className="card-body">
        <p className="eyebrow text-violet-700">{event.category}</p>
        <h3>{event.name}</h3>
        <p className="meta">
          <CalendarDays />
          {when(event.startsAt)}
        </p>
        <p className="meta">
          <MapPin />
          {event.venue}
        </p>
        <div className="price-row">
          <div>
            <strong>{money(event.ticketPrice)}</strong>
            <small>{event.availableSeats} seats left</small>
          </div>
          {book && <button className="primary" disabled={!!unavailable} onClick={book}>
            {unavailable || 'Book'}
          </button>}
        </div>
      </div>
    </article>
  )
}

function BookingCard({ booking, cancel }) {
  const cancelled = booking.status === 'CANCELLED'
  const past = started(booking)
  return (
    <article className="card card-body">
      <div className="flex justify-between items-center gap-2">
        <span className="muted">Booking #{booking.id}</span>
        <span className={cancelled || past ? 'muted' : 'badge'}>
          {cancelled ? 'Cancelled' : past ? 'Ended' : 'Confirmed'}
        </span>
      </div>
      <h3>{booking.eventName}</h3>
      <p className="meta">
        <CalendarDays />
        {when(booking.startsAt)}
      </p>
      <p className="meta">
        <Ticket />
        {booking.tickets} {booking.tickets === 1 ? 'ticket' : 'tickets'}
      </p>
      {booking.bookedAt && <small>Booked {when(booking.bookedAt)}</small>}
      <div className="price-row">
        <strong>{money(booking.totalPrice)}</strong>
        {!cancelled && !past && (
          <button className="secondary text-rose-700" onClick={cancel}>
            Cancel booking
          </button>
        )}
      </div>
    </article>
  )
}

function Purchase({ event, close, finish }) {
  const [count, setCount] = useState(1)
  async function submit() {
    await api('/events/' + event.id + '/book', 'POST', { tickets: count })
    finish('Booking confirmed')
  }
  return (
    <Modal
      title="Book tickets"
      close={close}
      submit={submit}
      confirm="Confirm booking"
      disabled={started(event)}
    >
      <div>
        <h3>{event.name}</h3>
        <p className="muted mt-2">
          {event.venue} · {when(event.startsAt)}
        </p>
      </div>
      <div className="flex gap-3 items-center">
        <button
          className="secondary"
          type="button"
          aria-label="Decrease tickets"
          disabled={count <= 1}
          onClick={() => setCount(count - 1)}
        >
          <Minus size={17} />
        </button>
        <input
          aria-label="Tickets"
          className="text-center"
          type="number"
          min="1"
          max={event.availableSeats}
          required
          value={count}
          onChange={(e) =>
            setCount(e.target.value === '' ? '' : Number(e.target.value))
          }
        />
        <button
          className="secondary"
          type="button"
          aria-label="Increase tickets"
          disabled={count >= event.availableSeats}
          onClick={() => setCount(Number(count) + 1)}
        >
          <Plus size={17} />
        </button>
      </div>
      <p>
        {event.availableSeats} seats left · {money(event.ticketPrice)} each
      </p>
      <div className="price-row">
        Total <strong>{money(count * event.ticketPrice)}</strong>
      </div>
    </Modal>
  )
}

export default function Dashboard({ user, logout, brand }) {
  const admin = user.role === 'ADMIN'
  const [page, setPage] = useState(admin ? 'Manage events' : 'Events')
  const [query, setQuery] = useState('')
  const [rows, setRows] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [selected, select] = useState(null)
  const [refresh, reload] = useState(0)
  const [now, tick] = useState(Date.now)
  const manage = page === 'Manage events' && admin
  const pages = ['Events', admin ? 'Manage events' : 'My bookings']
  const history = page === 'My bookings'
  useEffect(() => {
    if (page !== 'Events' || selected) return
    const refreshEvents = () => reload((n) => n + 1)
    window.addEventListener('focus', refreshEvents)
    return () => window.removeEventListener('focus', refreshEvents)
  }, [page, selected])

  useEffect(() => {
    // Recheck availability at the next start time without polling the API.
    const upcoming = rows
      ?.map((row) => time(row.startsAt).getTime())
      .filter((value) => value > now)
    if (!upcoming?.length) return
    const delay = Math.min(Math.min(...upcoming) - Date.now() + 10, 2147483647)
    const timer = setTimeout(() => tick(Date.now()), Math.max(0, delay))
    return () => clearTimeout(timer)
  }, [rows, now])
  useEffect(() => {
    let active = true
    setError('')
    setRows(null)
    api(
      history ? '/bookings/me' : query ? '/events/search?' + query : '/events',
    )
      .then((data) => {
        if (active) setRows(data)
      })
      .catch((err) => {
        if (active) setError(err.message)
      })
    return () => {
      active = false
    }
  }, [page, query, refresh, history])
  function finish(text) {
    select(null)
    setNotice(text)
    reload((n) => n + 1)
  }
  async function cancel() {
    const updated = await api('/bookings/' + selected.id + '/cancel', 'POST')
    setRows(rows.map((row) => (row.id === updated.id ? updated : row)))
    select(null)
    setNotice('Booking cancelled')
  }
  return (
    <>
      <header>
        <div className="wrap topbar">
          {brand}
          <nav>
            {pages.map((name, i) => (
              <button
                key={name}
                aria-current={page === name ? 'page' : undefined}
                onClick={() => {
                  if (name === page) reload(n => n + 1)
                  else {
                    setPage(name)
                    setQuery('')
                    setNotice('')
                    setRows(null)
                  }
                }}
              >
                {i === 1 ? <Ticket /> : i === 0 ? <Compass /> : null}
                {name}
              </button>
            ))}
          </nav>
          <div className="flex gap-3 items-center">
            <span className="avatar" title={user.email}>
              {user.email[0].toUpperCase()}
            </span>
            <button aria-label="Sign out" title="Sign out" onClick={logout}>
              <LogOut size={19} />
            </button>
          </div>
        </div>
      </header>
      <main className="wrap pb-14">
        {manage ? (
          <h1 className="page-title">Manage events</h1>
        ) : history ? (
          <h1 className="page-title">My bookings</h1>
        ) : (
          <>
            <div className="banner">
              <p className="eyebrow">
                <span className="pulse" /> FIND YOUR NEXT EXPERIENCE
              </p>
              <h1>Discover events</h1>
            </div>
            <SearchForm
              query={query}
              search={(value) => {
                setQuery(value)
                setNotice('')
                reload((n) => n + 1)
              }}
            />
            <h2 className="section-title">
              {query ? 'Search results' : 'Upcoming events'}{' '}
              {rows && <span>{rows.length}</span>}
            </h2>
          </>
        )}
        {notice && (
          <div role="status" className="notice">
            <CheckCircle size={19} />
            {notice}
            <button
              className="ml-auto"
              aria-label="Dismiss"
              onClick={() => setNotice('')}
            >
              <X size={18} />
            </button>
          </div>
        )}
        {error ? (
          <div role="alert">
            {error}{' '}
            <button className="link" onClick={() => reload((n) => n + 1)}>
              Retry
            </button>
          </div>
        ) : !rows ? (
          <p>Loading…</p>
        ) : manage ? (
          <Admin rows={rows} finish={finish} />
        ) : !rows.length ? (
          <div className="empty">
            <Ticket />
            <h3>
              {history
                ? 'No bookings yet'
                : query
                  ? 'No matching events'
                  : 'No upcoming events'}
            </h3>
            <p className="muted">
              {history
                ? 'Your tickets will appear here after you book.'
                : query
                  ? 'Try a different name or date range.'
                  : 'Check back soon for new shows.'}
            </p>
          </div>
        ) : (
          <div className="cards">
            {rows.map((row) =>
              history ? (
                <BookingCard
                  key={row.id}
                  booking={row}
                  cancel={() => select(row)}
                />
              ) : (
                <EventCard key={row.id} event={row} book={admin ? null : () => select(row)} />
              ),
            )}
          </div>
        )}
      </main>
      {selected &&
        (history ? (
          <Modal
            title="Cancel booking?"
            close={() => select(null)}
            submit={cancel}
            confirm="Confirm cancellation"
            danger
            disabled={started(selected)}
          >
            <p>
              Release {selected.tickets}{' '}
              {selected.tickets === 1 ? 'ticket' : 'tickets'} for{' '}
              <b>{selected.eventName}</b>? This cannot be undone.
            </p>
          </Modal>
        ) : (
          <Purchase
            event={selected}
            close={() => select(null)}
            finish={finish}
          />
        ))}
    </>
  )
}
