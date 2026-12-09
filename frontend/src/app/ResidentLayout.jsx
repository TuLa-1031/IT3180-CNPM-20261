import { useMemo, useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { useApp } from '../App'
import { Icon, MoonMark } from '../components/Icons'
import { statusMeta } from '../lib/format'
import NotificationBell from '../features/notifications/NotificationBell'

// Menu nghiệp vụ của cư dân: Hộ của tôi + 4 mục theo kế hoạch.
const NAV = [
  ['/resident/household', 'Hộ của tôi', 'home'],
  ['/resident/bills', 'Hóa đơn', 'receipt'],
  ['/resident/feedbacks', 'Phản ánh', 'info'],
  ['/resident/vehicles', 'Gửi xe', 'car'],
  ['/resident/notifications', 'Thông báo', 'alert']
]

// Trang tài khoản nằm ở chân sidebar, không tính vào 4 mục nghiệp vụ.
const ACCOUNT = ['/resident/account', 'Tài khoản', 'user']

export default function ResidentLayout() {
  const { user, logout } = useApp()
  const [open, setOpen] = useState(false)
  const location = useLocation()

  const current = useMemo(() => {
    const match = NAV.find(([to]) => location.pathname === to || location.pathname.startsWith(`${to}/`))
    return match || (location.pathname === ACCOUNT[0] ? ACCOUNT : undefined)
  }, [location.pathname])
  const initials = (user?.fullName || user?.username || '?')
    .split(' ').filter(Boolean).slice(-2).map((word) => word[0]).join('').toUpperCase()

  return (
    <div className="app">
      <a className="skip-link" href="#app-content">Bỏ qua đến nội dung chính</a>
      <aside className={`sidebar ${open ? 'open' : ''}`}>
        <NavLink to="/resident" className="brand" onClick={() => setOpen(false)}>
          <div className="brand-mark"><MoonMark /></div>
          <div><div className="brand-name">BlueMoon</div><span className="brand-caption">CỔNG CƯ DÂN</span></div>
        </NavLink>
        <nav className="nav" aria-label="Menu cư dân">
          <div className="nav-group">
            <div className="nav-label">Cư dân</div>
            {NAV.map(([to, label, icon]) => (
              <NavLink key={to} to={to}
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setOpen(false)}>
                <Icon name={icon} size={18} />
                <span>{label}</span>
              </NavLink>
            ))}
          </div>
        </nav>
        <div className="sidebar-foot">
          <NavLink to={ACCOUNT[0]}
            className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
            onClick={() => setOpen(false)} style={{ marginBottom: 10 }}>
            <Icon name="user" size={17} />
            <span>{ACCOUNT[1]}</span>
          </NavLink>
          <div className="user-chip">
            <div className="avatar">{initials}</div>
            <div style={{ flex: 1, minWidth: 0 }}>
              <div className="u-name" style={{ whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{user?.fullName}</div>
              <div className="u-role">{statusMeta(user?.role)[0]}</div>
            </div>
            <button className="icon-btn" onClick={logout} aria-label="Đăng xuất" title="Đăng xuất"><Icon name="logout" size={17} /></button>
          </div>
        </div>
      </aside>

      <div className="main">
        <header className="topbar">
          <button className="icon-btn menu-toggle" onClick={() => setOpen(!open)} aria-label="Mở menu" aria-expanded={open}>
            <Icon name="menu" size={20} />
          </button>
          <div className="crumb">BlueMoon <span style={{ margin: '0 6px' }}>/</span> <strong>{current ? current[1] : 'Trang chủ'}</strong></div>
          <div className="topbar-spacer" />
          <NotificationBell />
          <div className="avatar" style={{ width: 32, height: 32, flex: '0 0 32px' }}>{initials}</div>
        </header>
        <main className="content" id="app-content"><Outlet /></main>
      </div>
    </div>
  )
}
