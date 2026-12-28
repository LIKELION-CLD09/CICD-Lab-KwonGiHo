export const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
// 예약 가능한 한 시간 단위 슬롯의 시작 시각(09:00 ~ 18:00)
export const HOURS = [9, 10, 11, 12, 13, 14, 15, 16, 17]
export const MAX_HOURS = 4

export const pad = (n) => String(n).padStart(2, '0')
export const ymd = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
export const isoAt = (d, hour) => `${ymd(d)}T${pad(hour)}:00:00`
export const startOfDay = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate())
export const addDays = (d, n) => {
  const x = new Date(d)
  x.setDate(x.getDate() + n)
  return x
}
export const sameDay = (a, b) => ymd(a) === ymd(b)

// 서버가 주는 "2026-12-09T10:00:00" 형식을 브라우저 로컬 시각으로 읽는다.
export function parseLocal(s) {
  const [d, t] = s.split('T')
  const [y, m, dd] = d.split('-').map(Number)
  const [h, mi] = t.split(':').map(Number)
  return new Date(y, m - 1, dd, h, mi)
}

export function fmtDateTime(s) {
  const d = parseLocal(s)
  return `${d.getMonth() + 1}/${d.getDate()} (${WEEKDAYS[d.getDay()]}) ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function fmtRange(start, end) {
  const e = parseLocal(end)
  return `${fmtDateTime(start)} – ${pad(e.getHours())}:${pad(e.getMinutes())}`
}

export const STATUS_LABEL = {
  PENDING: '승인 대기',
  APPROVED: '확정',
  REJECTED: '반려',
  CANCELED: '취소',
  COMPLETED: '이용 완료',
  NO_SHOW: '노쇼',
}
