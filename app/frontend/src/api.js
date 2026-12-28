// 백엔드 API 호출 공통 모듈. JWT는 Authorization: Bearer 헤더로 보내고, 401이면 로그인 화면으로 돌아가게 한다.
const TOKEN_KEY = 'reservation.session'

export function loadSession() {
  try {
    return JSON.parse(localStorage.getItem(TOKEN_KEY)) || null
  } catch {
    return null
  }
}

export function saveSession(session) {
  localStorage.setItem(TOKEN_KEY, JSON.stringify(session))
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
}

let onUnauthorized = () => {}
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler
}

export async function api(path, { method = 'GET', body, auth = true } = {}) {
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (auth) {
    const session = loadSession()
    if (session?.accessToken) headers.Authorization = `Bearer ${session.accessToken}`
  }

  let res
  try {
    res = await fetch(path, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined })
  } catch {
    throw new ApiError(0, 'NETWORK_ERROR', '서버에 연결할 수 없습니다. 백엔드가 실행 중인지 확인해 주세요.')
  }

  if (res.status === 204) return null
  const data = await res.json().catch(() => null)

  if (!res.ok) {
    // 로그인 요청 자체의 401(비밀번호 오류)은 만료로 취급하지 않는다.
    if (res.status === 401 && auth) onUnauthorized()
    throw new ApiError(res.status, data?.code ?? 'ERROR', data?.message ?? '요청을 처리하지 못했습니다.')
  }
  return data
}

export class ApiError extends Error {
  constructor(status, code, message) {
    super(message)
    this.status = status
    this.code = code
  }
}

export const login = (email, password) =>
  api('/api/auth/login', { method: 'POST', body: { email, password }, auth: false })

export const signup = (name, email, password) =>
  api('/api/auth/signup', { method: 'POST', body: { name, email, password }, auth: false })
