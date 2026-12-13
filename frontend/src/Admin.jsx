import { useState } from 'react'
import { Plus, Pencil, Trash2 } from 'lucide-react'
import { api } from './api'
import { Modal, when, money, time } from './shared'

function localStart(utc) {
  if (!utc) return ''
  const date = time(utc)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 19)
}

function Editor({ event, close, finish }) {
  const edit = !!event.id
  async function submit(form) {
    const data = Object.fromEntries(form)
    data.startsAt = new Date(data.startsAt).toISOString().slice(0, 19)
    data.availableSeats = Number(data.availableSeats)
    data.ticketPrice = Number(data.ticketPrice)
    await api(
      edit ? '/events/' + event.id : '/events',
      edit ? 'PUT' : 'POST',
      data,
    )
    finish(edit ? 'Event updated' : 'Event created')
  }
  return (
    <Modal
      title={edit ? 'Edit event' : 'New event'}
      submit={submit}
      close={close}
      confirm={edit ? 'Save changes' : 'Create event'}
    >
      <div className="grid gap-3">
        <label>
          Event name
          <input
            name="name"
            defaultValue={event.name}
            maxLength={200}
            required
          />
        </label>
        <div className="grid grid-cols-2 gap-3">
          <label>
            Event code
            <input
              name="eventCode"
              defaultValue={event.eventCode}
              maxLength={64}
              required
            />
          </label>
          <label>
            Category
            <input
              name="category"
              defaultValue={event.category}
              maxLength={100}
              required
            />
          </label>
        </div>
        <label>
          Venue
          <input
            name="venue"
            defaultValue={event.venue}
            maxLength={255}
            required
          />
        </label>
        <label>
          Local start
          <input
            name="startsAt"
            defaultValue={localStart(event.startsAt)}
            type="datetime-local"
            step="1"
            required
          />
        </label>
        <div className="grid grid-cols-2 gap-3">
          <label>
            Ticket price
            <input
              name="ticketPrice"
              defaultValue={event.ticketPrice}
              type="number"
              min="0"
              step="0.01"
              required
            />
          </label>
          <label>
            Available seats
            <input
              name="availableSeats"
              defaultValue={event.availableSeats}
              type="number"
              min="0"
              required
            />
          </label>
        </div>
      </div>
    </Modal>
  )
}

export default function Admin({ rows, finish }) {
  const [action, setAction] = useState(null)
  const close = () => setAction(null)
  function done(message) {
    close()
    finish(message)
  }
  async function submit(form) {
    const path = '/events/' + action.event.id
    if (action.type === 'delete') {
      await api(path, 'DELETE')
      done('Event deleted')
    } else {
      await api(path + '/add-seats', 'POST', {
        seats: Number(form.get('seats')),
      })
      done('Seats added')
    }
  }
  return (
    <>
      <div className="flex justify-between items-center mb-5">
        <b>{rows.length} upcoming</b>
        <button
          className="primary"
          onClick={() => setAction({ type: 'edit', event: {} })}
        >
          <Plus size={17} />
          New event
        </button>
      </div>
      <div className="grid gap-4">
        {rows.map((event) => (
          <article key={event.id} className="admin-row">
            <div className="min-w-0">
              <p className="eyebrow text-violet-700">{event.eventCode}</p>
              <h3 className="my-2">{event.name}</h3>
              <p className="muted">
                {event.venue} · {when(event.startsAt)}
              </p>
              <p className="mt-2 font-bold">
                {money(event.ticketPrice)} · {event.availableSeats} available
              </p>
            </div>
            <div className="flex flex-wrap gap-2">
              <button
                className="secondary"
                onClick={() => setAction({ type: 'edit', event })}
              >
                <Pencil size={15} />
                Edit
              </button>
              <button
                className="secondary"
                onClick={() => setAction({ type: 'seats', event })}
              >
                Add seats
              </button>
              <button
                className="secondary text-rose-700"
                onClick={() => setAction({ type: 'delete', event })}
              >
                <Trash2 size={15} />
                Delete
              </button>
            </div>
          </article>
        ))}
      </div>
      {action?.type === 'edit' && (
        <Editor event={action.event} close={close} finish={done} />
      )}
      {action?.type === 'seats' && (
        <Modal
          title="Add seats"
          confirm="Confirm addition"
          submit={submit}
          close={close}
        >
          <p>
            {action.event.name} · {action.event.availableSeats} seats available
          </p>
          <label>
            Seats to add
            <input type="number" min="1" name="seats" required />
          </label>
        </Modal>
      )}
      {action?.type === 'delete' && (
        <Modal
          title="Delete event?"
          confirm="Delete event"
          danger
          submit={submit}
          close={close}
        >
          <p>
            Remove <b>{action.event.name}</b> permanently? Events with booking
            history cannot be deleted.
          </p>
        </Modal>
      )}
    </>
  )
}
