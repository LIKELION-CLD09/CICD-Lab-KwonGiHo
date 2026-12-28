import { useState } from 'react'
import Reserve from './Reserve.jsx'
import MyReservations from './MyReservations.jsx'
import Admin from './Admin.jsx'

// 로그인 후 화면의 틀. 직원은 예약하기/내 예약, 관리자는 관리자 화면(이어서 구현)을 본다.
export default function Home({ session, onLogout }) {
  const isAdmin = session.role === 'ADMIN'
  const [tab, setTab] = useState('reserve')
  const [refreshKey, setRefreshKey] = useState(0)

  return (
    <div className="app">
      <header className="topbar">
        <div className="topbar-left">
          <div className="topbar-brand">
            <strong>LEGAL STUDIO</strong>
            <span>{isAdmin ? '예약 관리' : '자원 예약'}</span>
          </div>
          {!isAdmin && (
            <nav className="topnav">
              <button className={tab === 'reserve' ? 'on' : ''} onClick={() => setTab('reserve')}>예약하기</button>
              <button className={tab === 'mine' ? 'on' : ''} onClick={() => setTab('mine')}>내 예약</button>
            </nav>
          )}
        </div>
        <div className="topbar-user">
          <span>{session.name}{isAdmin ? '' : ' 님'}</span>
          <button className="ghost" onClick={onLogout}>로그아웃</button>
        </div>
      </header>

      {isAdmin ? (
        <Admin />
      ) : tab === 'reserve' ? (
        <Reserve onReserved={() => setRefreshKey((k) => k + 1)} />
      ) : (
        <MyReservations refreshKey={refreshKey} />
      )}
    </div>
  )
}
