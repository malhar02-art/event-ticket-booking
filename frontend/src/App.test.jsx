import { expect, it, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import App from './App'

const user = { email: 'test@example.com', role: 'USER' }
const click = async (name) =>
  userEvent.click(await screen.findByRole('button', { name }))
const fill = (label, value) =>
  userEvent.type(screen.getByLabelText(label), value)

function server(routes = {}) {
  const calls = []
  vi.stubGlobal('fetch', async (url, init) => {
    const key = init.method + ' ' + url
    calls.push({ key, ...init })
    const data =
      routes[key] ?? { 'GET /api/auth/me': user, 'GET /api/events': [] }[key]
    if (data === 204) return new Response(null, { status: 204 })
    if (data === undefined) throw Error('Unexpected request: ' + key)
    return Response.json(data, { status: data.statusCode || 200 })
  })
  return calls
}

it('registers, signs in with JWT and signs out', async () => {
  const calls = server({
    'POST /api/auth/register': user,
    'POST /api/auth/login': { token: 'jwt' },
  })
  render(<App />)
  await click('Create account')
  await fill('Full name', 'Sam')
  await fill('Email address', user.email)
  await fill('Password', 'test-pass-123')
  await click('Create account')
  await screen.findByText('Discover events')
  expect(JSON.parse(calls[0].body)).toEqual({
    name: 'Sam',
    email: user.email,
    password: 'test-pass-123',
  })
  expect(
    calls.find((c) => c.key === 'GET /api/auth/me').headers.Authorization,
  ).toBe('Bearer jwt')
  await click('Sign out')
  expect(sessionStorage.getItem('token')).toBeNull()
  expect(screen.getByRole('button', { name: 'Sign in' })).toBeVisible()
})

it('shows login errors without starting a session', async () => {
  server({
    'POST /api/auth/login': { statusCode: 401, detail: 'Invalid credentials' },
  })
  render(<App />)
  await fill('Email address', user.email)
  await fill('Password', 'incorrect')
  await click('Sign in')
  expect(await screen.findByRole('alert')).toHaveTextContent(
    'Invalid credentials',
  )
  expect(sessionStorage.getItem('token')).toBeNull()
})

const event = {
  id: 7,
  eventCode: 'JAZZ',
  name: 'Jazz Night',
  venue: 'City Hall',
  category: 'Music',
  startsAt: '2099-09-02T15:30:00',
  ticketPrice: 250,
  availableSeats: 3,
}

function signedIn(routes = {}) {
  sessionStorage.setItem('token', 'jwt')
  const calls = server({ 'GET /api/events': [event], ...routes })
  render(<App />)
  return calls
}

it('searches using every supported filter and clears filters', async () => {
  const key =
    'GET /api/events/search?name=Jazz&venue=Hall&category=Music&from=2099-01-01&to=2099-12-31&minPrice=10&maxPrice=200'
  const calls = signedIn({ [key]: [] })
  await screen.findByText('Jazz Night')
  expect(screen.queryByRole('button', { name: 'Manage events' })).toBeNull()
  await fill('Search events', 'Jazz')
  await click('Filters')
  for (const [label, value] of Object.entries({
    Venue: 'Hall',
    Category: 'Music',
    From: '2099-01-01',
    To: '2099-12-31',
    'Min price': '10',
    'Max price': '200',
  })) {
    await fill(label, value)
  }
  await click('Search')
  await screen.findByText('No matching events')
  expect(calls.at(-1).key).toBe(key)
  await click('Clear filters')
  await screen.findByText('Jazz Night')
})

it('disables booking for sold out and started events', async () => {
  signedIn({
    'GET /api/events': [
      { ...event, availableSeats: 0 },
      { ...event, id: 8, startsAt: '2001-01-01T10:00:00' },
    ],
  })
  expect(await screen.findByRole('button', { name: 'Sold out' })).toBeDisabled()
  expect(screen.getByRole('button', { name: 'Started' })).toBeDisabled()
})

it('books with a quantity and calculated total then cancels a personal booking', async () => {
  const booking = {
    id: 3,
    eventId: 7,
    eventName: event.name,
    tickets: 2,
    totalPrice: 500,
    startsAt: event.startsAt,
    status: 'CONFIRMED',
  }
  const calls = signedIn({
    'POST /api/events/7/book': booking,
    'GET /api/bookings/me': [booking],
    'POST /api/bookings/3/cancel': { ...booking, status: 'CANCELLED' },
  })
  await click('Book')
  await click('Increase tickets')
  expect(screen.getByRole('dialog')).toHaveTextContent('₹500')
  await click('Confirm booking')
  await screen.findByText('Booking confirmed')
  expect(JSON.parse(calls.find((c) => c.key.endsWith('/book')).body)).toEqual({
    tickets: 2,
  })
  await click('My bookings')
  await click('Cancel booking')
  await click('Confirm cancellation')
  await screen.findByText('Cancelled')
  expect(screen.queryByText('Cancel booking')).toBeNull()
})

it('hides cancellation for past bookings and signs out on expired sessions', async () => {
  signedIn({
    'GET /api/bookings/me': [
      {
        id: 4,
        eventName: 'Past gig',
        startsAt: '2001-01-01T00:00:00',
        status: 'CONFIRMED',
        totalPrice: 50,
        tickets: 1,
      },
    ],
    'GET /api/events/search?name=Expired': { statusCode: 401 },
  })
  await click('My bookings')
  await screen.findByText('Past gig')
  expect(screen.queryByText('Cancel booking')).toBeNull()
  await click('Events')
  await fill('Search events', 'Expired')
  await click('Search')
  await screen.findByText(/session expired/i)
})

function admin(routes) {
  return signedIn({ 'GET /api/auth/me': { ...user, role: 'ADMIN' }, ...routes })
}

it('creates and edits an event using UTC and numeric inventory', async () => {
  const calls = admin({ 'POST /api/events': event, 'PUT /api/events/7': event })
  await click('Manage events')
  await click('New event')
  const fields = {
    'Event code': 'JAZZ',
    'Event name': 'Jazz Night',
    Venue: 'City Hall',
    Category: 'Music',
    'Local start': '2099-09-02T15:30',
    'Ticket price': '250',
    'Available seats': '3',
  }
  for (const [label, value] of Object.entries(fields)) {
    if (label === 'Local start')
      fireEvent.change(screen.getByLabelText(label), { target: { value } })
    else await fill(label, value)
  }
  await click('Create event')
  await screen.findByText('Event created')
  const data = JSON.parse(calls.find((c) => c.key === 'POST /api/events').body)
  expect(data.ticketPrice).toBe(250)
  expect(data.startsAt).toBe(
    new Date(fields['Local start']).toISOString().slice(0, 19),
  )
  await click('Edit')
  await fill('Event name', ' Live')
  await click('Save changes')
  await screen.findByText('Event updated')
  expect(
    JSON.parse(calls.find((c) => c.key === 'PUT /api/events/7').body),
  ).toEqual({
    ...event,
    id: undefined,
    name: 'Jazz Night Live',
  })
})

it('adds seats and reports protected booking history on delete', async () => {
  const calls = admin({
    'POST /api/events/7/add-seats': event,
    'DELETE /api/events/7': {
      statusCode: 409,
      detail: 'Cannot delete an event with bookings',
    },
  })
  await click('Manage events')
  await click('Add seats')
  await fill('Seats to add', '8')
  await click('Confirm addition')
  await screen.findByText('Seats added')
  expect(
    JSON.parse(calls.find((c) => c.key.endsWith('/add-seats')).body),
  ).toEqual({ seats: 8 })
  await click('Delete')
  await click('Delete event')
  expect(await screen.findByRole('alert')).toHaveTextContent(
    'Cannot delete an event with bookings',
  )
})

it('confirms successful deletion', async () => {
  admin({ 'DELETE /api/events/7': 204 })
  await click('Manage events')
  await click('Delete')
  await click('Delete event')
  await screen.findByText('Event deleted')
})

it('opens the admin workspace only after admin sign-in', async () => {
  const calls = server({
    'POST /api/auth/login': { token: 'jwt' },
    'GET /api/auth/me': { ...user, role: 'ADMIN' },
    'GET /api/events': [event],
  })
  render(<App />)
  await click('Admin')
  expect(screen.queryByText('Create account')).toBeNull()
  await fill('Email address', user.email)
  await fill('Password', 'test-only-123')
  await click('Sign in as admin')
  await screen.findByText('New event')
  expect(JSON.parse(calls[0].body).portal).toBe('ADMIN')
  expect(screen.queryByText('My bookings')).toBeNull()
  await click('Events')
  await screen.findByText('Jazz Night')
  expect(screen.queryByText('Book')).toBeNull()
})

it('refuses a user session on the admin sign-in screen', async () => {
  server({ 'POST /api/auth/login': { token: 'jwt' } })
  render(<App />)
  await click('Admin')
  await fill('Email address', user.email)
  await fill('Password', 'test-only-123')
  await click('Sign in as admin')
  expect(await screen.findByRole('alert')).toHaveTextContent(/user sign-in/i)
  expect(sessionStorage.getItem('token')).toBeNull()
})

it('loads newly published events when the user returns to the tab', async () => {
  const events = []
  signedIn({ 'GET /api/events': events })
  await screen.findByText('No upcoming events')
  events.push(event)
  fireEvent.focus(window)
  await screen.findByText('Jazz Night')
})
