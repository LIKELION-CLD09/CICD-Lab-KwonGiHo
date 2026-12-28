import { useState } from 'react'
import { signup } from '../api.js'
import AuthShell from './AuthShell.jsx'

export default function Signup({ onDone, onBack }) {
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setBusy(true)
    try {
      await signup(name, email, password)
      onDone()
    } catch (err) {
      setError(err.status === 409 ? '이미 가입된 이메일입니다.' : err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthShell
      eyebrow="SIGN UP"
      title={<>직원 계정을<br />만들어 주세요.</>}
      lead="가입한 계정은 일반 직원 권한으로 만들어집니다. 관리자 계정은 총무팀이 별도로 발급합니다."
    >
      <h2>직원 회원가입</h2>
      <form onSubmit={submit}>
        <label>
          이름
          <input value={name} onChange={(e) => setName(e.target.value)} maxLength={50} placeholder="홍길동" required autoFocus />
        </label>
        <label>
          회사 이메일
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="name@company.com" required />
          <span className="field-note">이미 가입된 이메일로는 다시 가입할 수 없습니다.</span>
        </label>
        <label>
          비밀번호
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} minLength={8} maxLength={64} placeholder="8자 이상" required />
        </label>
        {error && <div className="error" role="alert">{error}</div>}
        <button className="primary" disabled={busy}>{busy ? '가입 중…' : '가입하기'}</button>
      </form>
      <p className="switch">
        이미 계정이 있으신가요? <button type="button" className="link" onClick={onBack}>로그인</button>
      </p>
    </AuthShell>
  )
}
