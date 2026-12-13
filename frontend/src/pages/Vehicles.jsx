import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../App'
import { Empty, Field, FormGrid, Icon, PageHead, SelectField, Stat, StatusBadge, TableFoot, TextArea, Toolbar } from '../components/ui'
import { Modal } from '../components/Modal'
import { date, money } from '../lib/format'
import { vehiclesApi } from '../features/vehicles/api'
import { VEHICLE_TYPE, errorText, vehicleTypeOptions } from '../features/vehicles/constants'

// Danh sách phương tiện lấy từ GET /api/vehicles. Kế toán chỉ xem, ban quản lý thêm được.
export default function Vehicles() {
  const { user, notify } = useApp()
  const canEdit = user?.role === 'ADMIN' || user?.role === 'MANAGER'
  const [rows, setRows] = useState([])
  const [state, setState] = useState('loading') // loading | ready | error
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [adding, setAdding] = useState(false)
  const [households, setHouseholds] = useState([])

  const load = useCallback(() => {
    setState('loading')
    vehiclesApi.list()
      .then((data) => { setRows(data); setState('ready') })
      .catch((err) => { setError(errorText(err)); setState('error') })
  }, [])

  useEffect(() => { load() }, [load])

  const openForm = () => {
    setAdding(true)
    vehiclesApi.households().then(setHouseholds).catch((err) => notify(errorText(err), 'err'))
  }

  const save = (form) => {
    if (!form.householdId) { notify('Chọn hộ gia đình', 'err'); return false }
    if (!String(form.licensePlate || '').trim()) { notify('Nhập biển số xe', 'err'); return false }
    vehiclesApi.create({
      householdId: Number(form.householdId),
      vehicleType: form.vehicleType,
      licensePlate: form.licensePlate.trim(),
      brand: String(form.brand || '').trim() || null,
      monthlyFee: form.monthlyFee === '' ? null : Number(form.monthlyFee),
      registeredDate: form.registeredDate || null,
      status: form.status,
      note: String(form.note || '').trim() || null
    })
      .then(() => { notify('Đã thêm phương tiện'); setAdding(false); load() })
      .catch((err) => notify(errorText(err), 'err'))
    return false
  }

  const toggleStatus = (vehicle) => {
    const next = vehicle.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    vehiclesApi.setStatus(vehicle.id, next)
      .then(() => {
        notify(next === 'ACTIVE' ? 'Đã kích hoạt phương tiện' : 'Đã ngừng phương tiện')
        load()
      })
      .catch((err) => notify(errorText(err), 'err'))
  }

  const term = search.trim().toLowerCase()
  const filtered = rows.filter((v) => !term
    || [v.licensePlate, v.brand, v.householdCode, v.ownerName].some((x) => String(x || '').toLowerCase().includes(term)))
  const count = (type) => rows.filter((v) => v.vehicleType === type).length

  return (
    <>
      <PageHead title="Phí gửi xe" sub="Quản lý phương tiện đăng ký và phí gửi xe hằng tháng">
        {canEdit && <button className="btn btn-primary" onClick={openForm}><Icon name="plus" size={16} />Thêm phương tiện</button>}
      </PageHead>
      <div className="grid grid-3" style={{ marginBottom: 18 }}>
        <Stat icon="car" tone="blue" label="Xe máy" value={count('MOTORBIKE')} note="70.000₫ / xe / tháng" />
        <Stat icon="car" tone="gold" label="Ô tô" value={count('CAR')} note="1.200.000₫ / xe / tháng" />
        <Stat icon="wallet" tone="green" label="Phí/tháng" value={money(rows.reduce((s, v) => s + Number(v.monthlyFee || 0), 0))} />
      </div>
      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm biển số, hãng xe, hộ…" />
        <div className="table-wrap">
          <table className="data">
            <thead><tr><th>Biển số</th><th>Loại xe</th><th>Hãng</th><th>Chủ hộ</th><th className="num">Phí/tháng</th><th>Ngày đăng ký</th><th>Trạng thái</th><th className="num">Thao tác</th></tr></thead>
            <tbody>
              {state === 'loading' && <tr><td colSpan={8}><Empty title="Đang tải phương tiện…" /></td></tr>}
              {state === 'error' && (
                <tr><td colSpan={8}>
                  <Empty title="Không tải được phương tiện" hint={error} />
                  <div style={{ textAlign: 'center' }}><button className="btn btn-ghost" onClick={load}>Thử lại</button></div>
                </td></tr>
              )}
              {state === 'ready' && !filtered.length && (
                <tr><td colSpan={8}><Empty title="Không tìm thấy phương tiện" hint="Thử thay đổi từ khóa tìm kiếm." /></td></tr>
              )}
              {state === 'ready' && filtered.map((v) => (
                <tr key={v.id}>
                  <td className="cell-main">{v.licensePlate}</td>
                  <td>{VEHICLE_TYPE[v.vehicleType] || v.vehicleType}</td>
                  <td>{v.brand || '—'}</td>
                  <td>{v.ownerName || v.householdCode || '—'}</td>
                  <td className="num">{money(v.monthlyFee)}</td>
                  <td>{date(v.registeredDate)}</td>
                  <td><StatusBadge value={v.status} /></td>
                  <td>
                    {canEdit ? (
                      <div className="row-actions">
                        <button className="mini-btn" onClick={() => toggleStatus(v)}>
                          {v.status === 'ACTIVE' ? 'Ngừng' : 'Kích hoạt'}
                        </button>
                      </div>
                    ) : <span style={{ color: 'var(--text-muted)' }}>—</span>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <TableFoot shown={state === 'ready' ? filtered.length : 0} total={rows.length} />
      </section>

      {adding && (
        <Modal title="Thêm phương tiện gửi xe" onClose={() => setAdding(false)} onConfirm={save}>
          <FormGrid>
            <SelectField label="Hộ gia đình" name="householdId" value=""
              options={[['', 'Chọn hộ…'], ...households.map((h) => [h.id, `${h.householdCode} · ${h.apartmentNumber} · ${h.ownerName}`])]} />
            <SelectField label="Loại xe" name="vehicleType" value="MOTORBIKE" options={vehicleTypeOptions} />
            <Field label="Biển số" name="licensePlate" required />
            <Field label="Hãng xe" name="brand" />
            <Field label="Phí/tháng (để trống: theo loại xe)" name="monthlyFee" type="number" step="1000" />
            <Field label="Ngày đăng ký" name="registeredDate" type="date" value={new Date().toISOString().slice(0, 10)} />
            <SelectField label="Trạng thái" name="status" value="ACTIVE" options={[['ACTIVE', 'Đang hoạt động'], ['INACTIVE', 'Ngừng hoạt động']]} />
            <TextArea label="Ghi chú" name="note" />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
