import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

const STATUS = { AVAILABLE: '이용 가능', MAINTENANCE: '점검 중', UNAVAILABLE: '사용 불가' }

// 자원 목록과 상태 변경·비활성화. 이용 예정 예약이 있으면 서버가 409로 막고 그 메시지를 그대로 보여 준다.
export default function AdminResources() {
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(() => {
    setLoading(true)
    api('/api/resources?size=100')
      .then((p) => setItems(p.content))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [])
  useEffect(() => { load() }, [load])

  const changeStatus = async (r, status) => {
    setError(''); setNotice('')
    try {
      await api(`/api/admin/resources/${r.id}/status`, { method: 'PATCH', body: { status } })
      setNotice(`${r.name}: ${STATUS[status]}(으)로 변경했습니다.`)
    } catch (e) {
      setError(`${r.name}: ${e.message}`)
    }
    load()
  }

  const deactivate = async (r) => {
    if (!window.confirm(`${r.name}을(를) 비활성화할까요? 예약 이력은 유지됩니다.`)) return
    setError(''); setNotice('')
    try {
      await api(`/api/admin/resources/${r.id}`, { method: 'DELETE' })
      setNotice(`${r.name}을(를) 비활성화했습니다.`)
    } catch (e) {
      setError(`${r.name}: ${e.message}`)
    }
    load()
  }

  return (
    <section className="panel">
      <div className="panel-title">자원 관리 <span className="count">{items.length}개</span></div>
      {error && <div className="error" role="alert">{error}</div>}
      {notice && <div className="notice">{notice}</div>}
      {loading ? <p className="muted">불러오는 중…</p> : (
        <ul className="my-list res-admin">
          {items.map((r) => (
            <li key={r.id}>
              <div className="my-main">
                <strong>{r.name}</strong>
                <span>{r.type === 'ROOM' ? `회의실 · ${r.capacity ?? '-'}인` : `장비 · ${r.modelName ?? ''}`} · {r.location}</span>
              </div>
              <select value={r.status} onChange={(e) => changeStatus(r, e.target.value)}>
                {Object.entries(STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
              </select>
              <button className="ghost-dark" onClick={() => deactivate(r)}>비활성화</button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
