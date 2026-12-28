import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import { fmtRange } from '../util.js'

// 승인 대기 요청 목록. 승인하거나 사유를 적어 반려한다.
export default function AdminPending() {
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [rejecting, setRejecting] = useState(null)
  const [reason, setReason] = useState('')

  const load = useCallback(() => {
    setLoading(true)
    api('/api/admin/reservations?status=PENDING&size=100')
      .then((p) => setItems([...p.content].sort((a, b) => a.startAt.localeCompare(b.startAt))))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [])
  useEffect(() => { load() }, [load])

  const act = async (id, path, body) => {
    setError('')
    try {
      await api(`/api/admin/reservations/${id}/${path}`, { method: 'PATCH', body })
      setRejecting(null)
      setReason('')
      load()
    } catch (e) {
      setError(e.message)
      load()
    }
  }

  return (
    <section className="panel">
      <div className="panel-title">승인 대기 요청 <span className="count">{items.length}건</span></div>
      {error && <div className="error" role="alert">{error}</div>}
      {loading ? <p className="muted">불러오는 중…</p> : !items.length ? <p className="muted">승인을 기다리는 요청이 없습니다.</p> : (
        <ul className="my-list admin-list">
          {items.map((r) => (
            <li key={r.id}>
              <div className="my-main">
                <strong>{r.resourceName}</strong>
                <span>{r.userName} · {fmtRange(r.startAt, r.endAt)}</span>
                <small>{r.purpose}</small>
                {rejecting === r.id && (
                  <div className="reject-row">
                    <input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="반려 사유 (필수)" maxLength={300} />
                    <button className="danger" disabled={!reason.trim()} onClick={() => act(r.id, 'reject', { reason: reason.trim() })}>반려 확정</button>
                    <button className="ghost-dark" onClick={() => { setRejecting(null); setReason('') }}>닫기</button>
                  </div>
                )}
              </div>
              <button className="primary small" onClick={() => act(r.id, 'approve')}>승인</button>
              <button className="ghost-dark" onClick={() => { setRejecting(r.id); setReason('') }}>반려</button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
