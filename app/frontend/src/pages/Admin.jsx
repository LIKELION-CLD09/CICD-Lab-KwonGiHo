import { useState } from 'react'
import AdminPending from './AdminPending.jsx'
import AdminCalendar from './AdminCalendar.jsx'
import AdminNoShow from './AdminNoShow.jsx'
import AdminResources from './AdminResources.jsx'

const TABS = [
  ['pending', '승인 대기'],
  ['calendar', '예약 현황'],
  ['noshow', '노쇼 현황'],
  ['resources', '자원 관리'],
]

// 관리자 화면: 상단 탭으로 네 가지 업무 화면을 전환한다.
export default function Admin() {
  const [tab, setTab] = useState('pending')
  return (
    <div className="page page-wide">
      <nav className="subtabs">
        {TABS.map(([key, label]) => (
          <button key={key} className={tab === key ? 'on' : ''} onClick={() => setTab(key)}>{label}</button>
        ))}
      </nav>
      {tab === 'pending' && <AdminPending />}
      {tab === 'calendar' && <AdminCalendar />}
      {tab === 'noshow' && <AdminNoShow />}
      {tab === 'resources' && <AdminResources />}
    </div>
  )
}
