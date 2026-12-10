import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../../../App'
import { Modal } from '../../../components/Modal'
import { Empty, FilterSelect, PageHead, StatusBadge, TableFoot, TextArea, Toolbar } from '../../../components/ui'
import { date } from '../../../lib/format'
import { cardsApi } from '../api'
import { CARD_FILTER, errorText } from '../constants'

export default function ParkingCards() {
  const { notify } = useApp()
  const [rows, setRows] = useState([])
  const [state, setState] = useState('loading') // loading | ready | error
  const [error, setError] = useState('')
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [locking, setLocking] = useState(null)
  const [reissuing, setReissuing] = useState(null)

  const load = useCallback(() => {
    setState('loading')
    cardsApi.list({ status })
      .then((data) => { setRows(data); setState('ready') })
      .catch((err) => { setError(errorText(err)); setState('error') })
  }, [status])

  useEffect(() => { load() }, [load])

  const lock = (form) => {
    cardsApi.lock(locking.id, String(form.reason || '').trim() || null)
      .then(() => { notify(`Đã khóa thẻ ${locking.cardCode}`); setLocking(null); load() })
      .catch((err) => { notify(errorText(err), 'err'); load() })
    return false
  }

  const reissue = () => {
    cardsApi.reissue(reissuing.id)
      .then((fresh) => { notify(`Đã cấp thẻ mới ${fresh?.cardCode || ''}`); setReissuing(null); load() })
      .catch((err) => { notify(errorText(err), 'err'); load() })
    return false
  }

  const term = search.trim().toLowerCase()
  const filtered = rows.filter((r) => !term
    || [r.cardCode, r.licensePlate].some((v) => String(v || '').toLowerCase().includes(term)))

  return (
    <>
      <PageHead title="Thẻ gửi xe" sub="Khóa thẻ và cấp lại thẻ gửi xe" />
      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm mã thẻ, biển số…"
          filter={<FilterSelect value={status} onChange={setStatus} options={CARD_FILTER} label="Lọc theo trạng thái" />} />
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr><th>Mã thẻ</th><th>Biển số</th><th>Trạng thái</th><th>Ngày cấp</th><th>Ghi chú</th><th className="num">Thao tác</th></tr>
            </thead>
            <tbody>
              {state === 'loading' && <tr><td colSpan={6}><Empty title="Đang tải thẻ…" /></td></tr>}
              {state === 'error' && (
                <tr><td colSpan={6}>
                  <Empty title="Không tải được thẻ gửi xe" hint={error} />
                  <div style={{ textAlign: 'center' }}><button className="btn btn-ghost" onClick={load}>Thử lại</button></div>
                </td></tr>
              )}
              {state === 'ready' && !filtered.length && (
                <tr><td colSpan={6}><Empty title="Chưa có thẻ gửi xe" hint="Thẻ được cấp tự động khi duyệt đăng ký." /></td></tr>
              )}
              {state === 'ready' && filtered.map((c) => (
                <tr key={c.id}>
                  <td className="cell-main">{c.cardCode}</td>
                  <td>{c.licensePlate || '—'}</td>
                  <td><StatusBadge value={c.status} /></td>
                  <td>{date(c.issuedDate)}</td>
                  <td>{c.status === 'LOCKED' && c.lockedReason ? `Khóa: ${c.lockedReason}` : (c.note || '—')}</td>
                  <td>
                    <div className="row-actions">
                      {c.status === 'ACTIVE' && <button className="mini-btn" onClick={() => setLocking(c)}>Khóa</button>}
                      {c.status !== 'REPLACED' && <button className="mini-btn" onClick={() => setReissuing(c)}>Cấp lại</button>}
                      {c.status === 'REPLACED' && <span style={{ color: 'var(--text-muted)' }}>—</span>}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <TableFoot shown={state === 'ready' ? filtered.length : 0} total={rows.length} />
      </section>

      {locking && (
        <Modal title={`Khóa thẻ ${locking.cardCode}`} confirmText="Khóa thẻ" onClose={() => setLocking(null)} onConfirm={lock}>
          <TextArea label="Lý do khóa (không bắt buộc)" name="reason" />
        </Modal>
      )}
      {reissuing && (
        <Modal title={`Cấp lại thẻ ${reissuing.cardCode}`} confirmText="Cấp lại" onClose={() => setReissuing(null)} onConfirm={reissue}>
          <p>Hệ thống sẽ tạo thẻ mới cho xe {reissuing.licensePlate}; thẻ {reissuing.cardCode} chuyển sang trạng thái "Đã thay thế".</p>
        </Modal>
      )}
    </>
  )
}
