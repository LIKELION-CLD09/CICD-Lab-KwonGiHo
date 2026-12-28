// 로그인·회원가입 공통 화면: 왼쪽 소개, 오른쪽 폼
export default function AuthShell({ eyebrow, title, lead, children }) {
  return (
    <div className="auth">
      <aside className="auth-hero">
        <div>
          <div className="brand">LEGAL STUDIO</div>
          <div className="brand-sub">자원 예약</div>
        </div>
        <div>
          <span className="hero-rule" />
          <h1>{title}</h1>
          <p>{lead}</p>
        </div>
        <small>(주)라이온테크 경영지원팀 · 총무</small>
      </aside>
      <main className="auth-form">
        <div className="eyebrow">{eyebrow}</div>
        {children}
      </main>
    </div>
  )
}
