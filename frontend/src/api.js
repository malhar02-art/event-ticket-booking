export async function api(path, method = 'GET', body) {
  const token = sessionStorage.getItem('token')
  const headers = { Accept: 'application/json, application/problem+json' }
  if (token) headers.Authorization = 'Bearer ' + token
  if (body) headers['Content-Type'] = 'application/json'
  const res = await fetch('/api' + path, {
    method,
    headers,
    body: JSON.stringify(body),
  })
  if (res.status === 204) return null
  const data = await res.json().catch(() => null)
  if (!res.ok) {
    if (res.status === 401 && token) window.dispatchEvent(new Event('expired'))
    const errors = Object.entries(data?.errors || {}).map(
      ([field, reason]) => field + ' ' + reason,
    )
    throw Error(
      errors.join('. ') ||
        data?.detail ||
        'Cannot reach the booking service. Please try again.',
    )
  }
  if (!data) throw Error('Unexpected server response')
  return data
}
