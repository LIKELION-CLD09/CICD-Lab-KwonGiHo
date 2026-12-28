import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import { STATUS_LABEL, fmtRange, parseLocal } from '../util.js'

export default function MyReservations({ refreshKey }) {
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(() => {
    setLoading(true)
    api('/api/reservations/me?size=100')
      .then((page) => setItems(page.content))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => { load() }, [load, refreshKey])

  const cancel = async (id) => {
    if (!window.confirm('이 예약을 취소할까요?')) return
    setError('')
    try {
      await api(`/api/reservations/${id}/cancel`, { method: 'PATCH' })
      load()
    } catch (e) {
      setError(e.message)
    }
  }

  const cancelable = (r) => ['PENDING', 'APPROVED'].includes(r.status) && parseLocal(r.startAt) > new Date()

  return (
    <div className="page">
      <div className="page-head">
        <div className="eyebrow">MY RESERVATIONS</div>
        <h2>내 예약</h2>
        <p>이용 시작 전의 대기·확정 예약은 취소할 수 있습니다.</p>
      </div>
      {error && <div className="error" role="alert">{error}</div>}
      <section className="panel">
        {loading ? <p className="muted">불러오는 중…</p> : !items.length ? <p className="muted">예약 내역이 없습니다.</p> : (
          <ul className="my-list">
            {items.map((r) => (
              <li key={r.id}>
                <div className="my-main">
                  <strong>{r.resourceName}</strong>
                  <span>{fmtRange(r.startAt, r.endAt)}</span>
                  <small>{r.purpose}{r.status === 'REJECTED' && r.rejectReason ? ` · 반려 사유: ${r.rejectReason}` : ''}</small>
                </div>
                <span className={`pill pill-${r.status.toLowerCase()}`}>{STATUS_LABEL[r.status] ?? r.status}</span>
                {cancelable(r) ? <button className="ghost-dark" onClick={() => cancel(r.id)}>예약 취소</button> : <span className="spacer" />}
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}
