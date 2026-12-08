import { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useApp } from '../../App'
import { Icon } from '../../components/Icons'
import { isResidentRole } from '../../lib/auth'
import { datetime } from '../../lib/format'
import { notificationsApi } from './api'

export default function NotificationBell() {
  const navigate = useNavigate()
  const { user } = useApp()
  const [items, setItems] = useState([])
  const [open, setOpen] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const wrapRef = useRef(null)

  const load = useCallback(() => {
    setLoading(true)
    setError('')
    notificationsApi.list()
      .then((rows) => setItems(rows))
      .catch((err) => setError(err.message || 'Không tải được thông báo'))
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => { load() }, [load])

  useEffect(() => {
    if (!open) return undefined
    const onDocumentClick = (event) => {
      if (wrapRef.current && !wrapRef.current.contains(event.target)) setOpen(false)
    }
    document.addEventListener('mousedown', onDocumentClick)
    return () => document.removeEventListener('mousedown', onDocumentClick)
  }, [open])

  const unread = items.filter((item) => !item.isRead).length

  const toggle = () => {
    const next = !open
    setOpen(next)
    if (next) load()
  }

  const openItem = (item) => {
    if (!item.isRead) {
      notificationsApi.read(item.id).catch(() => {})
      setItems((prev) => prev.map((row) => (row.id === item.id ? { ...row, isRead: true } : row)))
    }
    setOpen(false)
    if (item.link) navigate(item.link)
  }

  const readAll = () => {
    notificationsApi.readAll()
      .then(() => setItems((prev) => prev.map((row) => ({ ...row, isRead: true }))))
      .catch((err) => setError(err.message || 'Không cập nhật được thông báo'))
  }

  const allPath = isResidentRole(user?.role) ? '/resident/notifications' : '/notifications'

  return (
    <div className="notif" ref={wrapRef}>
      <button className="icon-btn notif-btn" type="button" onClick={toggle}
        aria-label={unread ? `Thông báo, ${unread} chưa đọc` : 'Thông báo'}
        aria-haspopup="dialog" aria-expanded={open}>
        <Icon name="bell" size={18} />
        {unread > 0 && <span className="notif-count">{unread > 9 ? '9+' : unread}</span>}
      </button>

      {open && (
        <div className="notif-panel" role="dialog" aria-label="Thông báo">
          <div className="notif-head">
            <div>
              <strong>Thông báo</strong>
              <span>{unread ? `${unread} chưa đọc` : 'Đã đọc hết'}</span>
            </div>
            {unread > 0 && (
              <button className="mini-btn" type="button" onClick={readAll}>Đọc tất cả</button>
            )}
          </div>

          <div className="notif-list">
            {loading && <div className="notif-empty">Đang tải…</div>}
            {!loading && error && <div className="notif-empty">{error}</div>}
            {!loading && !error && items.length === 0 && (
              <div className="notif-empty">Chưa có thông báo nào.</div>
            )}
            {!loading && !error && items.slice(0, 8).map((item) => (
              <button key={item.id} type="button"
                className={`notif-item ${item.isRead ? '' : 'unread'}`}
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

          <button className="notif-foot" type="button"
            onClick={() => { setOpen(false); navigate(allPath) }}>
            Xem tất cả thông báo
          </button>
        </div>
      )}
    </div>
  )
}
