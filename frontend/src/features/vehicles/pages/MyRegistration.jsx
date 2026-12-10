import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../../../App'
import { Empty, Field, FormGrid, PageHead, SelectField, StatusBadge } from '../../../components/ui'
import { date } from '../../../lib/format'
import { cardsApi, registrationsApi } from '../api'
import { VEHICLE_TYPE, errorText, requestCode, vehicleTypeOptions } from '../constants'

// Cư dân: gửi yêu cầu đăng ký xe, xem trạng thái yêu cầu và thẻ của hộ mình.
export default function MyRegistration() {
  const { notify, user } = useApp()
  const [registrations, setRegistrations] = useState([])
  const [cards, setCards] = useState([])
  const [state, setState] = useState('loading') // loading | ready | error
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const load = useCallback(() => {
    setState('loading')
    Promise.all([registrationsApi.list(), cardsApi.list()])
      .then(([regs, cardRows]) => { setRegistrations(regs); setCards(cardRows); setState('ready') })
      .catch((err) => { setError(errorText(err)); setState('error') })
  }, [])

  useEffect(() => { load() }, [load])

  const submit = (e) => {
    e.preventDefault()
    const formEl = e.currentTarget
    const form = Object.fromEntries(new FormData(formEl))
    if (!String(form.licensePlate || '').trim()) { notify('Nhập biển số xe', 'err'); return }
    if (!String(form.ownerName || '').trim()) { notify('Nhập tên chủ xe', 'err'); return }
    setSaving(true)
    registrationsApi.create({
      licensePlate: form.licensePlate.trim(),
      vehicleType: form.vehicleType,
      brand: String(form.brand || '').trim() || null,
      ownerName: form.ownerName.trim()
    })
      .then(() => {
        notify('Đã gửi yêu cầu đăng ký, vui lòng chờ ban quản lý duyệt')
        formEl.reset()
        load()
      })
      .catch((err) => notify(errorText(err), 'err'))
      .finally(() => setSaving(false))
  }

  return (
    <>
      <PageHead title="Gửi xe" sub="Đăng ký gửi xe và xem thẻ gửi xe của hộ bạn" />

      <section className="card" style={{ padding: 20, marginBottom: 18 }}>
        <h3 style={{ margin: '0 0 12px' }}>Đăng ký xe mới</h3>
        <form onSubmit={submit}>
          <FormGrid>
            <Field label="Biển số" name="licensePlate" placeholder="VD: 29A-123.45" required />
            <SelectField label="Loại xe" name="vehicleType" value="MOTORBIKE" options={vehicleTypeOptions} />
            <Field label="Hãng xe" name="brand" placeholder="VD: Honda Vision" />
            <Field label="Chủ xe" name="ownerName" value={user?.fullName || ''} required />
          </FormGrid>
          <div style={{ marginTop: 14 }}>
            <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Đang gửi…' : 'Gửi yêu cầu'}</button>
          </div>
        </form>
      </section>

      <section className="card" style={{ marginBottom: 18 }}>
        <div style={{ padding: '16px 20px 0' }}><h3 style={{ margin: 0 }}>Yêu cầu của hộ bạn</h3></div>
        <div className="table-wrap">
          <table className="data">
            <thead><tr><th>Mã</th><th>Biển số</th><th>Loại xe</th><th>Gửi ngày</th><th>Trạng thái</th><th>Lý do từ chối</th></tr></thead>
            <tbody>
              {state === 'loading' && <tr><td colSpan={6}><Empty title="Đang tải…" /></td></tr>}
              {state === 'error' && (
                <tr><td colSpan={6}>
                  <Empty title="Không tải được dữ liệu" hint={error} />
                  <div style={{ textAlign: 'center' }}><button className="btn btn-ghost" onClick={load}>Thử lại</button></div>
                </td></tr>
              )}
              {state === 'ready' && !registrations.length && (
                <tr><td colSpan={6}><Empty title="Chưa có yêu cầu nào" hint="Điền biểu mẫu phía trên để đăng ký gửi xe." /></td></tr>
              )}
              {state === 'ready' && registrations.map((r) => (
                <tr key={r.id}>
                  <td className="cell-main">{requestCode(r.id)}</td>
                  <td>{r.licensePlate}<div style={{ color: 'var(--text-muted)', fontSize: 12 }}>{r.brand || ''}</div></td>
                  <td>{VEHICLE_TYPE[r.vehicleType] || r.vehicleType}</td>
                  <td>{date(r.createdAt)}</td>
                  <td><StatusBadge value={r.status} /></td>
                  <td>{r.rejectReason || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="card">
        <div style={{ padding: '16px 20px 0' }}><h3 style={{ margin: 0 }}>Thẻ gửi xe của hộ bạn</h3></div>
        <div className="table-wrap">
          <table className="data">
            <thead><tr><th>Mã thẻ</th><th>Biển số</th><th>Trạng thái</th><th>Ngày cấp</th></tr></thead>
            <tbody>
              {state === 'ready' && !cards.length && (
                <tr><td colSpan={4}><Empty title="Chưa có thẻ gửi xe" hint="Thẻ được cấp khi yêu cầu đăng ký được duyệt." /></td></tr>
              )}
              {state === 'ready' && cards.map((c) => (
                <tr key={c.id}>
                  <td className="cell-main">{c.cardCode}</td>
                  <td>{c.licensePlate || '—'}</td>
                  <td><StatusBadge value={c.status} /></td>
                  <td>{date(c.issuedDate)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </>
  )
}
