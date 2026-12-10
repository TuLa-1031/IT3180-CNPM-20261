import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../../../App'
import { Modal } from '../../../components/Modal'
import { Empty, FilterSelect, PageHead, StatusBadge, TableFoot, TextArea, Toolbar } from '../../../components/ui'
import { registrationsApi } from '../api'
import { REGISTRATION_FILTER, VEHICLE_TYPE, errorText, requestCode } from '../constants'

export default function VehicleRegistrations() {
  const { notify } = useApp()
  const [rows, setRows] = useState([])
  const [state, setState] = useState('loading') // loading | ready | error
  const [error, setError] = useState('')
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [rejecting, setRejecting] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const load = useCallback(() => {
    setState('loading')
    registrationsApi.list({ status })
      .then((data) => { setRows(data); setState('ready') })
      .catch((err) => { setError(errorText(err)); setState('error') })
  }, [status])

  useEffect(() => { load() }, [load])

  const approve = (row) => {
    setBusyId(row.id)
    registrationsApi.approve(row.id)
      .then(() => { notify(`Đã duyệt ${requestCode(row.id)}, xe và thẻ đã được tạo`); load() })
      .catch((err) => { notify(errorText(err), 'err'); load() })
      .finally(() => setBusyId(null))
  }

  const reject = (form) => {
    const reason = String(form.reason || '').trim()
    if (!reason) { notify('Nhập lý do từ chối', 'err'); return false }
    registrationsApi.reject(rejecting.id, reason)
      .then(() => { notify(`Đã từ chối ${requestCode(rejecting.id)}`); setRejecting(null); load() })
      .catch((err) => { notify(errorText(err), 'err'); load() })
    return false
  }

  const term = search.trim().toLowerCase()
  const filtered = rows.filter((r) => !term
    || [r.licensePlate, r.householdCode, r.apartmentNumber, r.ownerName].some((v) => String(v || '').toLowerCase().includes(term)))

  return (
    <>
      <PageHead title="Đăng ký gửi xe" sub="Duyệt yêu cầu đăng ký gửi xe của cư dân" />
      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm biển số, hộ, chủ xe…"
          filter={<FilterSelect value={status} onChange={setStatus} options={REGISTRATION_FILTER} label="Lọc theo trạng thái" />} />
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr><th>Mã</th><th>Hộ</th><th>Biển số</th><th>Loại xe</th><th>Trạng thái</th><th>Lý do từ chối</th><th className="num">Thao tác</th></tr>
            </thead>
            <tbody>
              {state === 'loading' && <tr><td colSpan={7}><Empty title="Đang tải yêu cầu…" /></td></tr>}
              {state === 'error' && (
                <tr><td colSpan={7}>
                  <Empty title="Không tải được yêu cầu" hint={error} />
                  <div style={{ textAlign: 'center' }}><button className="btn btn-ghost" onClick={load}>Thử lại</button></div>
                </td></tr>
              )}
              {state === 'ready' && !filtered.length && (
                <tr><td colSpan={7}><Empty title="Chưa có yêu cầu đăng ký" hint="Yêu cầu của cư dân sẽ hiện ở đây." /></td></tr>
              )}
              {state === 'ready' && filtered.map((r) => (
                <tr key={r.id}>
                  <td className="cell-main">{requestCode(r.id)}</td>
                  <td>{r.householdCode ? `${r.householdCode} · ${r.apartmentNumber}` : '—'}</td>
                  <td>{r.licensePlate}<div style={{ color: 'var(--text-muted)', fontSize: 12 }}>{r.ownerName}</div></td>
                  <td>{VEHICLE_TYPE[r.vehicleType] || r.vehicleType}</td>
                  <td><StatusBadge value={r.status} /></td>
                  <td>{r.rejectReason || '—'}</td>
                  <td>
                    <div className="row-actions">
                      {r.status === 'PENDING' ? (
                        <>
                          <button className="mini-btn" disabled={busyId === r.id} onClick={() => approve(r)}>Duyệt</button>
                          <button className="mini-btn" disabled={busyId === r.id} onClick={() => setRejecting(r)}>Từ chối</button>
                        </>
                      ) : <span style={{ color: 'var(--text-muted)' }}>—</span>}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <TableFoot shown={state === 'ready' ? filtered.length : 0} total={rows.length} />
      </section>

      {rejecting && (
        <Modal title={`Từ chối ${requestCode(rejecting.id)} · ${rejecting.licensePlate}`} confirmText="Từ chối"
          onClose={() => setRejecting(null)} onConfirm={reject}>
          <TextArea label="Lý do từ chối (bắt buộc)" name="reason" />
        </Modal>
      )}
    </>
  )
}
