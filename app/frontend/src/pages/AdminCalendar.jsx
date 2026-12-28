import { useCallback, useEffect, useMemo, useState } from 'react'
import { api } from '../api.js'
import { HOURS, STATUS_LABEL, WEEKDAYS, pad, parseLocal, ymd } from '../util.js'

const ACTIVE = ['PENDING', 'APPROVED']

// 한 달 예약 현황(달력) + 선택한 날짜의 자원별 타임라인. 이용 완료·노쇼 처리도 여기서 한다.
export default function AdminCalendar() {
  const today = new Date()
  const [month, setMonth] = useState(new Date(today.getFullYear(), today.getMonth(), 1))
  const [day, setDay] = useState(ymd(today))
  const [items, setItems] = useState([])
  const [resources, setResources] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api('/api/resources?size=100').then((p) => setResources(p.content)).catch((e) => setError(e.message))
  }, [])

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    const from = `${ymd(month)}T00:00:00`
    const next = new Date(month.getFullYear(), month.getMonth() + 1, 1)
    const to = `${ymd(next)}T00:00:00`
    try {
      let all = []
      let page = 0
      let totalPages = 1
      while (page < totalPages) {
        const p = await api(`/api/admin/reservations?from=${from}&to=${to}&size=100&page=${page}`)
        all = all.concat(p.content)
        totalPages = p.totalPages
        page += 1
      }
      setItems(all)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [month])
  useEffect(() => { load() }, [load])

  const byDay = useMemo(() => {
    const m = {}
    for (const r of items) {
      if (!ACTIVE.includes(r.status) && r.status !== 'COMPLETED' && r.status !== 'NO_SHOW') continue
      const k = r.startAt.slice(0, 10)
      m[k] = (m[k] || 0) + 1
    }
    return m
  }, [items])

  const cells = useMemo(() => {
    const first = month.getDay()
    const last = new Date(month.getFullYear(), month.getMonth() + 1, 0).getDate()
    const arr = Array(first).fill(null)
    for (let d = 1; d <= last; d++) arr.push(new Date(month.getFullYear(), month.getMonth(), d))
    return arr
  }, [month])

  const act = async (id, path) => {
    setError('')
    try {
      await api(`/api/admin/reservations/${id}/${path}`, { method: 'PATCH' })
    } catch (e) {
      setError(e.message)
    }
    load()
  }

  const dayItems = items.filter((r) => r.startAt.startsWith(day) && !['CANCELED', 'REJECTED'].includes(r.status))
  const rows = resources.filter((res) => dayItems.some((r) => r.resourceId === res.id))
  const moveMonth = (n) => setMonth(new Date(month.getFullYear(), month.getMonth() + n, 1))

  return (
    <div className="two-col">
      <section className="panel">
        <div className="month-head">
          <button className="ghost-dark" onClick={() => moveMonth(-1)}>이전 달</button>
          <strong>{month.getFullYear()}년 {month.getMonth() + 1}월</strong>
          <button className="ghost-dark" onClick={() => moveMonth(1)}>다음 달</button>
        </div>
        <div className="calendar">
          {WEEKDAYS.map((w) => <div key={w} className="cal-head">{w}</div>)}
          {cells.map((d, i) => d ? (
            <button key={i} className={`cal-day${ymd(d) === day ? ' on' : ''}`} onClick={() => setDay(ymd(d))}>
              {d.getDate()}
              {byDay[ymd(d)] ? <small>{byDay[ymd(d)]}건</small> : null}
            </button>
          ) : <div key={i} />)}
        </div>
        {loading && <p className="muted">불러오는 중…</p>}
      </section>

      <section className="panel">
        <div className="panel-title">{day.replace(/-/g, '.')} 타임라인</div>
        {error && <div className="error" role="alert">{error}</div>}
        {!rows.length ? <p className="muted">이 날짜의 예약이 없습니다.</p> : (
          <div className="timeline">
            <div className="tl-row tl-head">
              <span />
              {HOURS.map((h) => <span key={h}>{pad(h)}</span>)}
            </div>
            {rows.map((res) => (
              <div key={res.id} className="tl-block">
                <div className="tl-name">{res.name}</div>
                {dayItems.filter((r) => r.resourceId === res.id).map((r) => {
                  const s = parseLocal(r.startAt)
                  const e = parseLocal(r.endAt)
                  const started = s <= new Date()
                  return (
                    <div key={r.id} className="tl-item">
                      <span className="tl-time">{pad(s.getHours())}:{pad(s.getMinutes())} – {pad(e.getHours())}:{pad(e.getMinutes())}</span>
                      <span>{r.userName}</span>
                      <span className={`pill pill-${r.status.toLowerCase()}`}>{STATUS_LABEL[r.status]}</span>
                      {r.status === 'APPROVED' && started && (
                        <>
                          <button className="ghost-dark" onClick={() => act(r.id, 'complete')}>이용 완료</button>
                          <button className="ghost-dark" onClick={() => act(r.id, 'no-show')}>노쇼</button>
                        </>
                      )}
                    </div>
                  )
                })}
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}
