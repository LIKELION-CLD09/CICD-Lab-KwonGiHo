import { useState } from 'react'
import { login } from '../api.js'
import AuthShell from './AuthShell.jsx'

export default function Login({ notice, onLogin, onSignup }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setBusy(true)
    try {
      onLogin(await login(email, password))
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthShell
      eyebrow="SIGN IN"
      title={<>회의실과 장비,<br />시간만 고르면 됩니다.</>}
      lead="로그인하면 오늘부터 한 달간의 예약 현황을 확인하고 바로 신청할 수 있습니다. 회의실은 즉시 확정되고, 장비는 총무팀 승인 후 확정됩니다."
    >
      <h2>로그인</h2>
      {notice && <div className="notice">{notice}</div>}
      <form onSubmit={submit}>
        <label>
          이메일
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="name@company.com" required autoFocus />
        </label>
        <label>
          비밀번호
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="비밀번호" required />
        </label>
        {error && <div className="error" role="alert">{error}</div>}
        <button className="primary" disabled={busy}>{busy ? '로그인 중…' : '로그인'}</button>
      </form>
      <p className="switch">
        처음이신가요? <button type="button" className="link" onClick={onSignup}>직원 회원가입</button>
      </p>
      <p className="hint">직원과 총무 관리자는 같은 화면에서 로그인하며, 계정 권한에 따라 화면이 달라집니다.</p>
    </AuthShell>
  )
}
