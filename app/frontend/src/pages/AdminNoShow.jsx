import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import { addDays, fmtRange, startOfDay, ymd } from '../util.js'

// 노쇼 현황: 기간을 정해 노쇼 처리된 예약을 이름·일시·자원별로 본다.
export default function AdminNoShow() {
  const [from, setFrom] = useState(ymd(addDays(startOfDay(new Date()), -30)))
  const [to, setTo] = useState(ymd(startOfDay(new Date())))
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(() => {
    setLoading(true)
    setError('')
    const end = ymd(addDays(new Date(`${to}T00:00:00`), 1))
    api(`/api/admin/reservations?status=NO_SHOW&from=${from}T00:00:00&to=${end}T00:00:00&size=100`)
      .then((p) => setItems(p.content))
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [from, to])
  useEffect(() => { load() }, [load])

  const counts = items.reduce((m, r) => ({ ...m, [r.userName]: (m[r.userName] || 0) + 1 }), {})

  return (
    <section className="panel">
      <div className="panel-title">노쇼 현황 <span className="count">{items.length}건</span></div>
      <div className="filter-row">
        <label>시작일 <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></label>
        <label>종료일 <input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></label>
      </div>
      {error && <div className="error" role="alert">{error}</div>}
      {loading ? <p className="muted">불러오는 중…</p> : !items.length ? <p className="muted">해당 기간에 노쇼 내역이 없습니다.</p> : (
        <>
          <p className="muted">{Object.entries(counts).map(([n, c]) => `${n} ${c}회`).join(' · ')}</p>
          <ul className="my-list noshow-list">
            {items.map((r) => (
              <li key={r.id}>
                <div className="my-main">
                  <strong>{r.userName}</strong>
                  <span>{r.resourceName} · {fmtRange(r.startAt, r.endAt)}</span>
                  <small>{r.purpose}</small>
                </div>
                <span className="pill pill-no_show">노쇼</span>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  )
}
