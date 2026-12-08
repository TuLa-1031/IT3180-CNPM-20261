import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useApp } from '../../../App'
import { Empty, PageHead } from '../../../components/ui'
import { datetime } from '../../../lib/format'
import { notificationsApi } from '../api'

export default function NotificationsPage() {
  const navigate = useNavigate()
  const { notify } = useApp()
  const [items, setItems] = useState([])
  const [state, setState] = useState('loading')
  const [error, setError] = useState('')
  const [onlyUnread, setOnlyUnread] = useState(false)

  const load = useCallback(() => {
    setState('loading')
    setError('')
    notificationsApi.list()
      .then((rows) => { setItems(rows); setState('ready') })
      .catch((err) => { setError(err.message || 'Không tải được thông báo'); setState('error') })
  }, [])

  useEffect(() => { load() }, [load])

  const unread = items.filter((item) => !item.isRead).length
  const visible = onlyUnread ? items.filter((item) => !item.isRead) : items

  const openItem = (item) => {
    if (!item.isRead) {
      notificationsApi.read(item.id).catch(() => {})
      setItems((prev) => prev.map((row) => (row.id === item.id ? { ...row, isRead: true } : row)))
    }
    if (item.link) navigate(item.link)
  }

  const readAll = () => {
    notificationsApi.readAll()
      .then(() => {
        setItems((prev) => prev.map((row) => ({ ...row, isRead: true })))
        notify('Đã đánh dấu tất cả là đã đọc')
      })
      .catch((err) => notify(err.message || 'Không cập nhật được thông báo', 'err'))
  }

  return (
    <>
      <PageHead title="Thông báo" sub="Hóa đơn, phản ánh, gửi xe và công việc liên quan đến bạn">
        <div style={{ display: 'flex', gap: 8 }}>
          <button className={`mini-btn ${onlyUnread ? 'accent' : ''}`} type="button"
            onClick={() => setOnlyUnread((value) => !value)}>
            {onlyUnread ? 'Hiện tất cả' : 'Chỉ chưa đọc'}
          </button>
          <button className="btn btn-ghost" type="button" onClick={readAll} disabled={!unread}>
            Đọc tất cả
          </button>
        </div>
      </PageHead>

      <section className="card">
        <div className="card-head">
          <div><h3>Hộp thư</h3><p>{unread ? `${unread} thông báo chưa đọc` : 'Bạn đã đọc hết thông báo'}</p></div>
        </div>
        <div className="card-body" style={{ paddingTop: 6, paddingBottom: 6 }}>
          {state === 'loading' && <Empty title="Đang tải thông báo…" />}
          {state === 'error' && (
            <div>
              <Empty title="Không tải được thông báo" hint={error} />
              <div style={{ textAlign: 'center', paddingBottom: 18 }}>
                <button className="btn btn-ghost" type="button" onClick={load}>Thử lại</button>
              </div>
            </div>
          )}
          {state === 'ready' && visible.length === 0 && (
            <Empty title={onlyUnread ? 'Không còn thông báo chưa đọc' : 'Chưa có thông báo'}
              hint="Thông báo sẽ xuất hiện khi có hóa đơn, phản hồi hoặc công việc mới." />
          )}
          {state === 'ready' && visible.map((item) => (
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
  )
}
