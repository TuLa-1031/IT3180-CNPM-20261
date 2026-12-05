import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useApp } from '../App'
import { Icon } from '../components/Icons'
import { Empty, PageHead } from '../components/ui'
import { datetime } from '../lib/format'
import { notificationsApi } from '../features/notifications/api'

const CARD_META = [
  { key: 'bills', title: 'Hóa đơn', icon: 'receipt', tone: 'gold', to: '/resident/bills',
    empty: 'Chưa có hóa đơn cần thanh toán' },
  { key: 'feedbacks', title: 'Phản ánh', icon: 'info', tone: 'blue', to: '/resident/feedbacks',
    empty: 'Chưa có phản ánh nào được phản hồi' },
  { key: 'vehicles', title: 'Gửi xe', icon: 'car', tone: 'green', to: '/resident/vehicles',
    empty: 'Chưa có yêu cầu gửi xe nào được xử lý' },
  { key: 'notifications', title: 'Thông báo', icon: 'bell', tone: 'red', to: '/resident/notifications',
    empty: 'Chưa có thông báo mới' }
]

export default function ResidentHome() {
  const navigate = useNavigate()
  const { user } = useApp()
  const [items, setItems] = useState([])
  const [state, setState] = useState('loading')
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setState('loading')
    setError('')
    notificationsApi.list()
      .then((rows) => { setItems(rows); setState('ready') })
      .catch((err) => { setError(err.message || 'Không tải được dữ liệu'); setState('error') })
  }, [])

  useEffect(() => { load() }, [load])

  const groups = useMemo(() => ({
    bills: items.filter((item) => item.type === 'INVOICE' || item.type === 'UTILITY_BILL'),
    feedbacks: items.filter((item) => item.type === 'FEEDBACK_RESPONSE' || item.type === 'FEEDBACK_OPEN'),
    vehicles: items.filter((item) => item.type === 'VEHICLE_REGISTRATION' || item.type === 'VEHICLE_REGISTRATION_PENDING'),
    notifications: items
  }), [items])

  const unread = items.filter((item) => !item.isRead).length

  const openItem = (item) => {
    if (!item.isRead) {
      notificationsApi.read(item.id).catch(() => {})
      setItems((prev) => prev.map((row) => (row.id === item.id ? { ...row, isRead: true } : row)))
    }
    if (item.link) navigate(item.link)
  }

  return (
    <>
      <PageHead title={`Xin chào, ${user?.fullName || 'cư dân'}`}
        sub="Hóa đơn, phản ánh, gửi xe và thông báo của hộ gia đình bạn" />

      {state === 'loading' && <section className="card"><Empty title="Đang tải dữ liệu…" /></section>}
      {state === 'error' && (
        <section className="card">
          <Empty title="Không tải được dữ liệu" hint={error} />
          <div style={{ textAlign: 'center', paddingBottom: 18 }}>
            <button className="btn btn-ghost" type="button" onClick={load}>Thử lại</button>
          </div>
        </section>
      )}

      {state === 'ready' && (
        <>
          <div className="grid grid-4" style={{ marginBottom: 18 }}>
            {CARD_META.map((meta) => {
              const rows = groups[meta.key] || []
              const latest = rows[0]
              return (
                <button className="card home-card" type="button" key={meta.key}
                  onClick={() => navigate(meta.to)}>
                  <div className="home-card-head">
                    <span className={`stat-icon ${meta.tone}`}><Icon name={meta.icon} size={19} /></span>
                    <span>
                      <span className="stat-label">{meta.title}</span>
                      <span className="home-card-count tabular">{rows.length}</span>
                    </span>
                  </div>
                  <div className="home-card-body">
                    {latest ? (
                      <>
                        <div className="home-card-title">{latest.title}</div>
                        <div className="home-card-text">{latest.content}</div>
                        <div className="home-card-time">{datetime(latest.createdAt)}</div>
                      </>
                    ) : (
                      <div className="home-card-text">{meta.empty}</div>
                    )}
                  </div>
                  <span className="home-card-link">
                    {meta.key === 'notifications' && unread ? `${unread} chưa đọc · ` : ''}Xem chi tiết →
                  </span>
                </button>
              )
            })}
          </div>

          <section className="card">
            <div className="card-head">
              <div><h3>Thông báo gần đây</h3><p>Cập nhật mới nhất từ Ban quản lý và hệ thống</p></div>
              <button className="mini-btn" type="button" onClick={() => navigate('/resident/notifications')}>
                Xem tất cả
              </button>
            </div>
            <div className="card-body" style={{ paddingTop: 6, paddingBottom: 6 }}>
              {items.length === 0 && (
                <Empty title="Chưa có thông báo"
                  hint="Thông báo sẽ xuất hiện khi có hóa đơn, phản hồi hoặc yêu cầu gửi xe được xử lý." />
              )}
              {items.slice(0, 6).map((item) => (
                <button key={item.id} type="button"
                  className={`notif-row ${item.isRead ? '' : 'unread'}`}
                  onClick={() => openItem(item)}>
                  <span className={`notif-mark ${item.isRead ? '' : 'on'}`} aria-hidden="true" />
                  <span className="notif-copy">
                    <span className="notif-title">{item.title}</span>
                    <span className="notif-text">{item.content}</span>
                    <span className="notif-time">{datetime(item.createdAt)}</span>
                  </span>
                </button>
              ))}
            </div>
          </section>
        </>
      )}
    </>
  )
}
