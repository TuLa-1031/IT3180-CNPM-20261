import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useApp } from '../App'
import { Badge, CheckboxField, Empty, Field, FilterSelect, FormGrid, Icon, PageHead, SelectField, StatusBadge, TextArea, Toolbar } from '../components/ui'
import { Modal } from '../components/Modal'
import { FEE_TYPE, date, money } from '../lib/format'
import { feesApi, paymentsApi } from '../features/fees/api'

const TYPE_OPTIONS = [
  ['', 'Tất cả loại phí'],
  ['SERVICE', 'Phí dịch vụ'],
  ['MANAGEMENT', 'Phí quản lý'],
  ['CONTRIBUTION', 'Đóng góp'],
  ['PARKING', 'Gửi xe'],
  ['UTILITY', 'Thu hộ']
]

const STATUS_OPTIONS = [
  ['', 'Tất cả trạng thái'],
  ['OPEN', 'Đang thu'],
  ['CLOSED', 'Đã kết thúc']
]

const EMPTY_FORM = {
  feeCode: '', name: '', feeType: 'SERVICE', calculationMethod: 'FIXED', unitPrice: 0,
  isMandatory: true, billingMonth: '', billingYear: '', startDate: '', dueDate: '',
  status: 'OPEN', description: ''
}

export default function Fees() {
  const { notify } = useApp()
  const navigate = useNavigate()
  const [rows, setRows] = useState([])
  const [payments, setPayments] = useState([])
  const [search, setSearch] = useState('')
  const [type, setType] = useState('')
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [modal, setModal] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)
  const [saving, setSaving] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const [fees, pays] = await Promise.all([
        feesApi.list({ status: status || undefined }),
        paymentsApi.list({})
      ])
      setRows(fees)
      setPayments(pays)
    } catch (err) {
      setRows([])
      setPayments([])
      setError(err.message || 'Không tải được danh sách khoản thu')
    } finally {
      setLoading(false)
    }
  }, [status])

  useEffect(() => { load() }, [load])

  const current = modal?.id ? rows.find((f) => f.id === modal.id) : null
  const term = search.trim().toLowerCase()
  const visible = rows
    .filter((f) => !type || f.feeType === type)
    .filter((f) => !term || [f.feeCode, f.name, f.description]
      .some((v) => String(v || '').toLowerCase().includes(term)))
    .sort((a, b) => b.id - a.id)

  const openCreate = () => { setForm(EMPTY_FORM); setModal({ type: 'edit' }) }
  const openEdit = (fee) => {
    setForm({
      feeCode: fee.feeCode, name: fee.name, feeType: fee.feeType,
      calculationMethod: fee.calculationMethod, unitPrice: fee.unitPrice ?? 0,
      isMandatory: fee.isMandatory, billingMonth: fee.billingMonth ?? '',
      billingYear: fee.billingYear ?? '', startDate: fee.startDate || '',
      dueDate: fee.dueDate || '', status: fee.status, description: fee.description || ''
    })
    setModal({ type: 'edit', id: fee.id })
  }

  const save = async (data) => {
    const body = {
      feeCode: String(data.feeCode || '').trim(),
      name: String(data.name || '').trim(),
      feeType: data.feeType,
      calculationMethod: data.calculationMethod,
      unitPrice: Number(data.unitPrice || 0),
      isMandatory: data.isMandatory === 'on',
      billingMonth: data.billingMonth ? Number(data.billingMonth) : null,
      billingYear: data.billingYear ? Number(data.billingYear) : null,
      startDate: data.startDate || null,
      dueDate: data.dueDate || null,
      status: data.status,
      description: String(data.description || '').trim()
    }
    setSaving(true)
    try {
      if (current) await feesApi.update(current.id, body)
      else await feesApi.create(body)
      notify(current ? 'Đã cập nhật khoản thu' : 'Đã tạo khoản thu')
      await load()
      return true
    } catch (err) {
      notify(err.message || 'Lưu khoản thu thất bại', 'err')
      return false
    } finally {
      setSaving(false)
    }
  }

  const generate = async (fee) => {
    try {
      const created = await feesApi.action('generate', fee.id)
      notify(`Đã sinh ${Array.isArray(created) ? created.length : 0} hóa đơn`)
      await load()
    } catch (err) {
      notify(err.message || 'Sinh hóa đơn thất bại', 'err')
    }
  }

  const close = async (fee) => {
    try {
      await feesApi.action('close', fee.id)
      notify('Đã đóng khoản thu')
      await load()
    } catch (err) {
      notify(err.message || 'Đóng khoản thu thất bại', 'err')
    }
  }

  const remove = async (fee) => {
    if (!window.confirm(`Xóa khoản thu ${fee.feeCode}?`)) return
    try {
      await feesApi.remove(fee.id)
      notify('Đã xóa khoản thu')
      await load()
    } catch (err) {
      notify(err.message || 'Xóa khoản thu thất bại', 'err')
    }
  }

  return (
    <>
      <PageHead title="Khoản thu" sub="Các khoản phí và đợt đóng góp theo kỳ">
        <button className="btn btn-primary" onClick={openCreate}><Icon name="plus" size={16} />Tạo khoản thu</button>
      </PageHead>

      <Toolbar value={search} onChange={setSearch} placeholder="Tìm mã, tên khoản thu…"
        filter={<>
          <FilterSelect label="Lọc loại phí" value={type} onChange={setType} options={TYPE_OPTIONS} />
          <FilterSelect label="Lọc trạng thái" value={status} onChange={setStatus} options={STATUS_OPTIONS} />
        </>} />

      {error && (
        <div className="empty" style={{ marginBottom: 18 }}>
          <p>{error}</p>
          <div className="hint" style={{ marginBottom: 12 }}>Kiểm tra kết nối máy chủ rồi thử lại.</div>
          <button className="btn btn-primary" onClick={load}>Thử lại</button>
        </div>
      )}

      {!error && loading && <div className="loading">Đang tải danh sách khoản thu…</div>}

      {!error && !loading && (
        <div className="grid grid-3">
          {visible.length ? visible.map((fee) => {
            const meta = FEE_TYPE[fee.feeType] || [fee.feeType, 'gray']
            const pay = payments.filter((p) => p.feeId === fee.id)
            const due = pay.reduce((s, p) => s + Number(p.amountDue || 0), 0)
            const collected = pay.reduce((s, p) => s + Number(p.amountPaid || 0), 0)
            const pct = due ? Math.round(collected / due * 100) : 0
            return (
              <article className="card" key={fee.id} style={{ display: 'flex', flexDirection: 'column', minHeight: 212 }}>
                <div style={{ padding: '17px 18px 0', display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10 }}>
                  <span className="code">{fee.feeCode}</span><Badge text={meta[0]} tone={meta[1]} />
                </div>
                <div style={{ padding: '12px 18px 0' }}>
                  <h3 style={{ fontSize: 15, fontWeight: 700, lineHeight: 1.4 }}>{fee.name}</h3>
                  <div style={{ fontSize: 12, color: 'var(--text-faint)', marginTop: 5 }}>
                    {fee.isMandatory ? 'Bắt buộc' : 'Tự nguyện'}, {fee.billingMonth ? `Tháng ${fee.billingMonth}/${fee.billingYear}` : `Năm ${fee.billingYear || '—'}`}
                  </div>
                </div>
                <div style={{ padding: '14px 18px 0', display: 'flex', justifyContent: 'space-between', fontSize: 12 }}>
                  <span className="muted">Đơn giá</span><strong className="tabular">{fee.unitPrice ? money(fee.unitPrice) : 'Tùy đóng góp'}</strong>
                </div>
                <div style={{ padding: '10px 18px 0' }}>
                  <div className="progress-line"><span style={{ width: `${pct}%` }} /></div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: 'var(--text-faint)', marginTop: 5 }}>
                    <span>Đã thu {pct}%</span><span>Hạn {date(fee.dueDate)}</span>
                  </div>
                </div>
                <div style={{ marginTop: 'auto', padding: '14px 18px', borderTop: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                  <StatusBadge value={fee.status} />
                  <div className="row-actions">
                    {fee.status === 'OPEN' && <>
                      <button className="mini-btn accent" onClick={() => navigate(`/payments?feeId=${fee.id}`)}>Thu phí</button>
                      <button className="mini-btn" onClick={() => generate(fee)}>Sinh</button>
                      <button className="mini-btn" onClick={() => close(fee)}>Đóng</button>
                    </>}
                    <button className="mini-btn" onClick={() => openEdit(fee)}>Sửa</button>
                    <button className="mini-btn" onClick={() => remove(fee)}>Xóa</button>
                  </div>
                </div>
              </article>
            )
          }) : (
            <div style={{ gridColumn: '1/-1' }}><Empty title="Chưa có khoản thu" hint="Tạo khoản thu đầu tiên để bắt đầu thu phí." /></div>
          )}
        </div>
      )}

      {modal?.type === 'edit' && (
        <Modal title={current ? 'Sửa khoản thu' : 'Tạo khoản thu mới'} wide onClose={() => setModal(null)} onConfirm={save}>
          <FormGrid>
            <Field label="Mã khoản thu" name="feeCode" value={form.feeCode} placeholder="DV-2026-12" required />
            <Field label="Tên khoản thu" name="name" value={form.name} required />
            <SelectField label="Loại phí" name="feeType" value={form.feeType} options={TYPE_OPTIONS.slice(1)} />
            <SelectField label="Tính tiền theo" name="calculationMethod" value={form.calculationMethod}
              options={[['PER_AREA', 'Theo diện tích (đ/m²)'], ['FIXED', 'Số tiền cố định'], ['BY_VEHICLE', 'Theo phương tiện'], ['BY_USAGE', 'Theo tiêu thụ'], ['VOLUNTARY', 'Tự nguyện']]} />
            <Field label="Đơn giá (đ)" name="unitPrice" type="number" step="1000" value={form.unitPrice} />
            <CheckboxField label="Khoản thu bắt buộc" name="isMandatory" checked={form.isMandatory} />
            <Field label="Tháng" name="billingMonth" type="number" min={1} max={12} value={form.billingMonth} />
            <Field label="Năm" name="billingYear" type="number" value={form.billingYear} />
            <Field label="Ngày bắt đầu" name="startDate" type="date" value={form.startDate} />
            <Field label="Hạn nộp" name="dueDate" type="date" value={form.dueDate} />
            <SelectField label="Trạng thái" name="status" value={form.status} options={STATUS_OPTIONS.slice(1)} />
            <TextArea label="Mô tả" name="description" value={form.description} />
          </FormGrid>
          {saving && <div className="hint" style={{ marginTop: 12 }}>Đang lưu…</div>}
        </Modal>
      )}
    </>
  )
}