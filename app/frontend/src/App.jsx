import { useEffect, useState } from 'react'
import { clearSession, loadSession, saveSession, setUnauthorizedHandler } from './api.js'
import Login from './pages/Login.jsx'
import Signup from './pages/Signup.jsx'
import Home from './pages/Home.jsx'

export default function App() {
  const [session, setSession] = useState(loadSession())
  const [view, setView] = useState('login') // login | signup
  const [notice, setNotice] = useState('')

  const logout = () => {
    clearSession()
    setSession(null)
    setView('login')
  }

  useEffect(() => {
    // 토큰이 만료되었거나 유효하지 않으면(401) 로그인 화면으로 돌려보낸다.
    setUnauthorizedHandler(() => {
      clearSession()
      setSession(null)
      setView('login')
      setNotice('로그인이 만료되었습니다. 다시 로그인해 주세요.')
    })
  }, [])

  const handleLogin = (data) => {
    const next = { accessToken: data.accessToken, role: data.role, name: data.name }
    saveSession(next)
    setSession(next)
    setNotice('')
  }

  if (session) return <Home session={session} onLogout={logout} />

  if (view === 'signup') {
    return (
      <Signup
        onDone={() => {
          setNotice('가입이 완료되었습니다. 로그인해 주세요.')
          setView('login')
        }}
        onBack={() => setView('login')}
      />
    )
  }

  return <Login notice={notice} onLogin={handleLogin} onSignup={() => { setNotice(''); setView('signup') }} />
}
