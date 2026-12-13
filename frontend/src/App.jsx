import { useEffect, useState } from 'react'
import {
  ArrowRight,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  ShieldCheck,
  Ticket,
  User,
} from 'lucide-react'
import Dashboard from './Dashboard'
import { api } from './api'

export function Brand() {
  return (
    <span className="brand">
      <i>
        <Ticket size={26} strokeWidth={2.5} />
      </i>
      encore
    </span>
  )
}

function Auth({ onLogin, message }) {
  const [portal, setPortal] = useState('USER')
  const admin = portal === 'ADMIN'
  const [register, setRegister] = useState(false)
  const [show, setShow] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(message)
  async function submit(e) {
    e.preventDefault()
    const { name, email, password } = Object.fromEntries(
      new FormData(e.currentTarget),
    )
    setBusy(true)
    setError('')
    try {
      if (register) {
        await api('/auth/register', 'POST', { name, email, password })
        setRegister(false)
      }
      const { token } = await api('/auth/login', 'POST', { email, password, portal })
      await onLogin(token, portal)
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }
  return (
    <main className="auth">
      <aside className="poster">
        <Brand />
        <div className="poster-copy">
          <p className="eyebrow">
            <span className="pulse" /> LIVE EVENTS & EXPERIENCES
          </p>
          <h2>
            Live in the
            <br />
            <em>moment.</em>
          </h2>
          <p>Discover events. Book tickets. Be there.</p>
        </div>
      </aside>
      <section className="auth-side">
        <form key={portal} onSubmit={submit} className="auth-form">
          <h1>{register ? 'Create your account' : admin ? 'Admin sign-in' : 'Welcome back'}</h1>
          <p className="muted">
            {register
              ? 'Get started with Encore.'
              : admin ? 'Manage events, prices and available seats.'
              : 'Sign in to find your next live experience.'}
          </p>
          {!register && (
            <div role="group" aria-label="Sign-in type" className="grid grid-cols-2 gap-1 rounded-xl bg-violet-50 p-1">
              {['USER', 'ADMIN'].map(role => (
                <button type="button" key={role} aria-pressed={portal === role}
                  disabled={busy}
                  className="flex items-center justify-center gap-2 rounded-lg py-2.5 text-sm font-bold text-slate-600 aria-pressed:bg-white aria-pressed:text-violet-700 aria-pressed:shadow-sm"
                  onClick={() => { setPortal(role); setError(''); setShow(false) }}>
                  {role === 'ADMIN' ? <><ShieldCheck size={17}/>Admin</> : <><User size={17}/>User</>}
                </button>
              ))}
            </div>
          )}
          {register && (
            <label>
              Full name
              <div className="field">
                <User />
                <input
                  name="name"
                  autoComplete="name"
                  maxLength={150}
                  placeholder="Your full name"
                  required
                />
              </div>
            </label>
          )}
          <label>
            Email address
            <div className="field">
              <Mail />
              <input
                type="email"
                name="email"
                placeholder="you@example.com"
                autoComplete="email"
                required
              />
            </div>
          </label>
          <div>
            <label htmlFor="password">Password</label>
            <div className="field">
              <LockKeyhole />
              <input
                id="password"
                type={show ? 'text' : 'password'}
                name="password"
                placeholder={
                  register ? 'At least 8 characters' : 'Enter your password'
                }
                minLength={register ? 8 : 1}
                autoComplete={register ? 'new-password' : 'current-password'}
                required
              />
              <button
                type="button"
                aria-label={show ? 'Hide password' : 'Show password'}
                onClick={() => setShow(!show)}
              >
                {show ? <EyeOff /> : <Eye />}
              </button>
            </div>
          </div>
          {error && <p role="alert">{error}</p>}
          <button className="primary" disabled={busy}>
            {busy ? 'Please wait…' : register ? 'Create account' : admin ? 'Sign in as admin' : 'Sign in'}{' '}
            <ArrowRight size={19} />
          </button>
          {admin ? <p className="text-center muted">Use an account with administrator access.</p> : <p className="text-center muted">
            {register ? 'Already a member?' : 'New to Encore?'}{' '}
            <button
              type="button"
              className="link"
              disabled={busy}
              onClick={() => {
                setRegister(!register)
                setError('')
              }}
            >
              {register ? 'Sign in' : 'Create account'}
            </button>
          </p>}
        </form>
      </section>
    </main>
  )
}

export default function App() {
  const [user, setUser] = useState(null)
  const [message, setMessage] = useState('')
  const [loading, setLoading] = useState(!!sessionStorage.getItem('token'))
  function logout(reason = '') {
    sessionStorage.removeItem('token')
    setUser(null)
    setMessage(reason)
  }
  async function login(token, portal) {
    sessionStorage.setItem('token', token)
    try {
      const profile = await api('/auth/me')
      if (portal && profile.role !== portal) {
        throw Error(profile.role === 'USER' ? 'Use User sign-in for this account.' : 'Use Admin sign-in for this account.')
      }
      setUser(profile)
    } catch (err) {
      logout(err.message)
      throw err
    }
  }
  useEffect(() => {
    const expired = () => logout('Your session expired. Please sign in again.')
    window.addEventListener('expired', expired)
    const token = sessionStorage.getItem('token')
    if (token)
      login(token)
        .catch(() => {})
        .finally(() => setLoading(false))
    return () => window.removeEventListener('expired', expired)
  }, [])
  if (loading) return <p className="p-10">Loading Encore…</p>
  if (!user) return <Auth onLogin={login} message={message} />
  return <Dashboard user={user} logout={() => logout()} brand={<Brand />} />
}
