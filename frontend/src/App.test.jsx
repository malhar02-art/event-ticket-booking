import { expect, it, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import App from './App'

const user = { email: 'test@example.com', role: 'USER' }
const click = async name => userEvent.click(await screen.findByRole('button', { name }))
const fill = (label, value) => userEvent.type(screen.getByLabelText(label), value)

function server(routes = {}) {
  const calls = []
  vi.stubGlobal('fetch', async (url, init) => {
    const key = init.method + ' ' + url
    calls.push({ key, ...init })
    const data = routes[key] ?? ({ 'GET /api/auth/me': user, 'GET /api/events': [] })[key]
    if (data === undefined) throw Error('Unexpected request: ' + key)
    return Response.json(data, { status: data.statusCode || 200 })
  })
  return calls
}

it('registers, signs in with JWT and signs out', async () => {
  const calls = server({ 'POST /api/auth/register': user, 'POST /api/auth/login': { token: 'jwt' } })
  render(<App />)
  await click('Create account')
  await fill('Full name', 'Sam')
  await fill('Email address', user.email)
  await fill('Password', 'test-pass-123')
  await click('Create account')
  await screen.findByText('Discover events')
  expect(JSON.parse(calls[0].body)).toEqual({ name: 'Sam', email: user.email, password: 'test-pass-123' })
  expect(calls.find(c => c.key === 'GET /api/auth/me').headers.Authorization).toBe('Bearer jwt')
  await click('Sign out')
  expect(sessionStorage.getItem('token')).toBeNull()
  expect(screen.getByRole('button', { name: 'Sign in' })).toBeVisible()
})

it('shows login errors without starting a session', async () => {
  server({ 'POST /api/auth/login': { statusCode: 401, detail: 'Invalid credentials' } })
  render(<App />)
  await fill('Email address', user.email)
  await fill('Password', 'incorrect')
  await click('Sign in')
  expect(await screen.findByRole('alert')).toHaveTextContent('Invalid credentials')
  expect(sessionStorage.getItem('token')).toBeNull()
})
