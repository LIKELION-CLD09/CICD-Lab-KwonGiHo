import { useEffect, useMemo, useState } from 'react'
import { api } from '../api.js'
import { HOURS, MAX_HOURS, WEEKDAYS, addDays, isoAt, pad, parseLocal, sameDay, startOfDay } from '../util.js'

const TYPE_FILTERS = [
  ['ALL', '전체'],
  ['ROOM', '회의실'],
  ['EQUIPMENT', '장비'],
]

function resourceTag(r) {
  if (r.status === 'MAINTENANCE') return { text: '점검 중', cls: 'tag-off' }
  if (r.status === 'UNAVAILABLE') return { text: '사용 불가', cls: 'tag-off' }
  return r.type === 'ROOM' ? { text: '즉시 확정', cls: 'tag-gold' } : { text: '승인 필요', cls: 'tag-pending' }
}

export default function Reserve({ onReserved }) {
  const today = useMemo(() => startOfDay(new Date()), [])
  const [resources, setResources] = useState([])
  const [typeFilter, setTypeFilter] = useState('ALL')
  const [selected, setSelected] = useState(null)
  const [booked, setBooked] = useState([]) // [{start: Date, end: Date}]
  const [day, setDay] = useState(today)
  const [picked, setPicked] = useState([])
  const [purpose, setPurpose] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api('/api/resources?size=100')
      .then((page) => setResources(page.content))
      .catch((e) => setError(e.message))
  }, [])

  const loadSchedule = (resource) => {
    if (!resource) return Promise.resolve(setBooked([]))
    const from = isoAt(today, 0)
    const to = isoAt(addDays(today, 31), 0)
    return api(`/api/resources/${resource.id}/schedule?from=${from}&to=${to}`)
      .then((list) => setBooked(list.map((s) => ({ start: parseLocal(s.startAt), end: parseLocal(s.endAt) }))))
      .catch((e) => setError(e.message))
  }

  useEffect(() => {
    setPicked([])
    loadSchedule(selected)
  }, [selected?.id])

  const slotRange = (d, h) => {
    const start = new Date(d.getFullYear(), d.getMonth(), d.getDate(), h)
    return [start, new Date(start.getTime() + 3600_000)]
  }
  const isBooked = (d, h) => {
    const [s, e] = slotRange(d, h)
    return booked.some((b) => b.start < e && b.end > s)
  }
  const isPast = (d, h) => slotRange(d, h)[0] < new Date()
  const bookedCount = (d) => HOURS.filter((h) => isBooked(d, h)).length

  const toggleHour = (h) => {
    setMessage('')
    setPicked((cur) => {
      if (cur.includes(h)) {
        // 양 끝 시간만 해제할 수 있고, 가운데를 누르면 그 시간부터 다시 고른다.
        if (cur.length === 1) return []
        if (h === cur[0] || h === cur[cur.length - 1]) return cur.filter((x) => x !== h)
        return [h]
      }
      if (cur.length && cur.length < MAX_HOURS && (h === cur[cur.length - 1] + 1 || h === cur[0] - 1)) {
        return [...cur, h].sort((a, b) => a - b)
      }
      return [h]
    })
  }

  const visible = resources.filter((r) => typeFilter === 'ALL' || r.type === typeFilter)
  const days = Array.from({ length: 31 }, (_, i) => addDays(today, i))
  const lead = today.getDay() // 첫 주의 빈 칸 수

  const submit = async () => {
    setError('')
    setMessage('')
    setBusy(true)
    try {
      const startHour = picked[0]
      const endHour = picked[picked.length - 1] + 1
      const res = await api('/api/reservations', {
        method: 'POST',
        body: { resourceId: selected.id, startAt: isoAt(day, startHour), endAt: isoAt(day, endHour), purpose },
      })
      setMessage(
        res.status === 'APPROVED'
          ? '예약이 확정되었습니다. "내 예약"에서 확인할 수 있습니다.'
          : '승인 대기 상태로 신청되었습니다. 총무팀 승인 후 확정됩니다.',
      )
      setPicked([])
      setPurpose('')
      await loadSchedule(selected)
      onReserved?.()
    } catch (e) {
      setError(e.message)
      await loadSchedule(selected)
    } finally {
      setBusy(false)
    }
  }

  const summary =
    selected && picked.length
      ? `${selected.name} · ${day.getMonth() + 1}/${day.getDate()} (${WEEKDAYS[day.getDay()]}) ${pad(picked[0])}:00 – ${pad(picked[picked.length - 1] + 1)}:00 (${picked.length}시간)`
      : ''

  return (
    <div className="page">
      <div className="page-head">
        <div className="eyebrow">RESERVATION</div>
        <h2>회의실과 공용 장비를<br />원하는 시간에 예약하세요</h2>
        <p>회의실은 즉시 확정되고, 장비는 총무팀 승인 후 확정됩니다. 1회 최대 4시간까지 예약할 수 있습니다.</p>
      </div>

      <div className="reserve-grid">
        <section className="panel">
          <h3><span className="step">1</span> 자원 선택</h3>
          <div className="segmented">
            {TYPE_FILTERS.map(([v, label]) => (
              <button key={v} className={typeFilter === v ? 'on' : ''} onClick={() => setTypeFilter(v)}>{label}</button>
            ))}
          </div>
          <div className="resource-list">
            {visible.map((r) => {
              const tag = resourceTag(r)
              const disabled = r.status !== 'AVAILABLE'
              return (
                <button
                  key={r.id}
                  className={`resource ${selected?.id === r.id ? 'on' : ''}`}
                  disabled={disabled}
                  onClick={() => { setSelected(r); setMessage(''); setError('') }}
                >
                  <div>
                    <strong>{r.name}</strong>
                    <small>
                      {r.location}
                      {r.type === 'ROOM' ? ` · ${r.capacity}인` : r.modelName ? ` · ${r.modelName}` : ''}
                    </small>
                  </div>
                  <span className={`tag ${tag.cls}`}>{tag.text}</span>
                </button>
              )
            })}
            {!visible.length && <p className="muted">표시할 자원이 없습니다.</p>}
          </div>
        </section>

        <section className="panel">
          <h3><span className="step">2</span> 날짜와 시간 선택</h3>
          {!selected ? (
            <p className="muted">왼쪽에서 자원을 먼저 선택해 주세요.</p>
          ) : (
            <>
              <p className="sub">{selected.name} · 오늘부터 한 달간 예약 현황 (붉은 표시는 예약된 시간 수)</p>
              <div className="calendar">
                {WEEKDAYS.map((w) => <div key={w} className="cal-head">{w}</div>)}
                {Array.from({ length: lead }, (_, i) => <div key={`b${i}`} />)}
                {days.map((d) => {
                  const n = bookedCount(d)
                  return (
                    <button
                      key={d.toISOString()}
                      className={`cal-day ${sameDay(d, day) ? 'on' : ''}`}
                      onClick={() => { setDay(d); setPicked([]); setMessage('') }}
                    >
                      <span>{d.getDate()}</span>
                      {n > 0 && <small>{n}시간</small>}
                    </button>
                  )
                })}
              </div>

              <div className="slots-head">
                {day.getMonth() + 1}월 {day.getDate()}일 ({WEEKDAYS[day.getDay()]}) 시간대
              </div>
              <div className="slots">
                {HOURS.map((h) => {
                  const taken = isBooked(day, h)
                  const past = isPast(day, h)
                  const on = picked.includes(h)
                  return (
                    <button
                      key={h}
                      className={`slot ${on ? 'on' : ''} ${taken ? 'taken' : ''}`}
                      disabled={taken || past}
                      onClick={() => toggleHour(h)}
                    >
                      {pad(h)}:00 – {pad(h + 1)}:00
                      <small>{taken ? '예약됨' : past ? '지남' : on ? '선택됨' : '예약 가능'}</small>
                    </button>
                  )
                })}
              </div>
            </>
          )}
        </section>
      </div>

      <section className="panel">
        <h3><span className="step">3</span> 신청 내용 확인</h3>
        {summary ? <p className="summary">{summary}</p> : <p className="muted">자원과 날짜, 시간을 선택하면 신청 내용이 표시됩니다.</p>}
        <div className="submit-row">
          <input value={purpose} onChange={(e) => setPurpose(e.target.value)} maxLength={200} placeholder="사용 목적 (예: 주간 회의)" />
          <button className="primary" disabled={!picked.length || !purpose.trim() || busy} onClick={submit}>
            {busy ? '신청 중…' : '예약 신청'}
          </button>
        </div>
        {error && <div className="error" role="alert">{error}</div>}
        {message && <div className="notice">{message}</div>}
      </section>
    </div>
  )
}
