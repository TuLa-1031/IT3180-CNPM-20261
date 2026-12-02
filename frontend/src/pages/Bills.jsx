import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../App'
import { Badge, Empty, Field, FilterSelect, FormGrid, Icon, PageHead, SelectField, StatusBadge, TableFoot, TextArea, Toolbar } from '../components/ui'
import { Modal } from '../components/Modal'
import { SERVICE_TYPE, money } from '../lib/format'
import { householdLookupApi, utilityBillsApi } from '../features/fees/api'

const STATUS_OPTIONS = [
  ['', 'Tất cả trạng thái'],
  ['UNPAID', 'Chưa nộp'],
  ['PAID', 'Đã nộp']
]

const SERVICE_OPTIONS = [['ELECTRICITY', 'Tiền điện'], ['WATER', 'Tiền nước'], ['INTERNET', 'Internet']]

const EMPTY_FORM = {
  householdId: '', serviceType: 'ELECTRICITY', billingMonth: new Date().getMonth() + 1,
  billingYear: new Date().getFullYear(), previousIndex: 0, currentIndex: 0,
  totalAmount: 0, providerName: '', note: ''
}

export default function Bills() {
  const { notify } = useApp()
  const [rows, setRows] = useState([])
  const [households, setHouseholds] = useState([])
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [modal, setModal] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const data = await utilityBillsApi.list({ status: status || undefined })
      setRows(data)
      if (!households.length) setHouseholds(await householdLookupApi.list())
    } catch (err) {
      setRows([])
      setError(err.message || 'Không tải được danh sách hóa đơn')
    } finally {
      setLoading(false)
    }
  }, [status, households.length])

  useEffect(() => { load() }, [load])

  const current = modal?.id ? rows.find((b) => b.id === modal.id) : null
  const household = (id) => households.find((h) => h.id === id)
  const term = search.trim().toLowerCase()
  const visible = rows.filter((b) => {
    const h = household(b.householdId)
    return !term || [h?.ownerName, h?.householdCode, b.providerName, SERVICE_TYPE[b.serviceType]?.[0]]
      .some((v) => String(v || '').toLowerCase().includes(term))
  })

  const openCreate = () => { setForm(EMPTY_FORM); setModal({ type: 'edit' }) }
  const openEdit = (bill) => {
    setForm({
      householdId: bill.householdId, serviceType: bill.serviceType,
      billingMonth: bill.billingMonth, billingYear: bill.billingYear,
      previousIndex: bill.previousIndex, currentIndex: bill.currentIndex,
      totalAmount: bill.totalAmount, providerName: bill.providerName || '', note: bill.note || ''
    })
    setModal({ type: 'edit', id: bill.id })
  }

  const save = async (data) => {
    const previousIndex = Number(data.previousIndex || 0)
    const currentIndex = Number(data.currentIndex || 0)
    const body = {
      householdId: Number(data.householdId),
      feeId: current?.feeId ?? null,
      serviceType: data.serviceType,
      billingMonth: Number(data.billingMonth),
      billingYear: Number(data.billingYear),
      previousIndex,
      currentIndex,
      totalAmount: Number(data.totalAmount || 0),
      providerName: String(data.providerName || '').trim(),
      note: String(data.note || '').trim()
    }
    if (currentIndex < previousIndex) {
      notify('Chỉ số hiện tại không được nhỏ hơn chỉ số trước', 'err')
      return false
    }
    setBusy(true)
    try {
      if (current) await utilityBillsApi.update(current.id, body)
      else await utilityBillsApi.create(body)
      notify(current ? 'Đã cập nhật hóa đơn' : 'Đã thêm hóa đơn')
      await load()
      return true
    } catch (err) {
      notify(err.message || 'Lưu hóa đơn thất bại', 'err')
      return false
    } finally {
      setBusy(false)
    }
  }

  const pay = async (bill) => {
    try {
      await utilityBillsApi.pay(bill.id)
      notify('Đã ghi nhận thu hộ')
      await load()
    } catch (err) {
      notify(err.message || 'Ghi nhận thu hộ thất bại', 'err')
    }
  }

  const remove = async (bill) => {
    if (!window.confirm('Xóa hóa đơn này?')) return
    try {
      await utilityBillsApi.remove(bill.id)
      notify('Đã xóa hóa đơn')
      await load()
    } catch (err) {
      notify(err.message || 'Xóa hóa đơn thất bại', 'err')
    }
  }

  return (
    <>
      <PageHead title="Thu hộ điện, nước, internet" sub="Hóa đơn thu hộ theo thông báo của đơn vị cung cấp">
        <button className="btn btn-primary" onClick={openCreate}><Icon name="plus" size={16} />Thêm hóa đơn</button>
      </PageHead>

      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm chủ hộ, nhà cung cấp…"
          filter={<FilterSelect label="Lọc trạng thái" value={status} onChange={setStatus} options={STATUS_OPTIONS} />} />

        {error && (
          <div className="empty">
            <p>{error}</p>
            <div className="hint" style={{ marginBottom: 12 }}>Kiểm tra kết nối máy chủ rồi thử lại.</div>
            <button className="btn btn-primary" onClick={load}>Thử lại</button>
          </div>
        )}

        {!error && loading && <div className="loading">Đang tải danh sách hóa đơn…</div>}

        {!error && !loading && (
          <>
            <div className="table-wrap">
              <table className="data">
                <thead><tr>
                  <th>Hộ gia đình</th><th>Dịch vụ</th><th>Kỳ</th><th className="num">Chỉ số</th><th className="num">Tiêu thụ</th>
                  <th className="num">Thành tiền</th><th>Nhà cung cấp</th><th>Trạng thái</th><th className="num">Thao tác</th>
                </tr></thead>
                <tbody>
                  {visible.length ? visible.map((b) => {
                    const meta = SERVICE_TYPE[b.serviceType] || [b.serviceType, 'gray']
                    return (
                      <tr key={b.id}>
                        <td className="cell-main">{household(b.householdId)?.ownerName || '—'}
                          <div className="cell-sub">{household(b.householdId)?.householdCode}</div></td>
                        <td><Badge text={meta[0]} tone={meta[1]} /></td>
                        <td>{b.billingMonth}/{b.billingYear}</td>
                        <td className="num">{b.previousIndex} → {b.currentIndex}</td>
                        <td className="num">{b.usageAmount}</td>
                        <td className="num" style={{ fontWeight: 600 }}>{money(b.totalAmount)}</td>
                        <td>{b.providerName || '—'}</td>
                        <td><StatusBadge value={b.paymentStatus} /></td>
                        <td><div className="row-actions">
                          {b.paymentStatus !== 'PAID' && <button className="mini-btn accent" onClick={() => pay(b)}>Đã thu</button>}
                          <button className="mini-btn" onClick={() => openEdit(b)}>Sửa</button>
                          <button className="mini-btn" onClick={() => remove(b)}>Xóa</button>
                        </div></td>
                      </tr>
                    )
                  }) : <tr><td colSpan={9}><Empty title="Không tìm thấy hóa đơn" hint="Thử thay đổi từ khóa hoặc bộ lọc." /></td></tr>}
                </tbody>
              </table>
            </div>
            <TableFoot shown={visible.length} total={rows.length} />
          </>
        )}
      </section>

      {modal?.type === 'edit' && (
        <Modal title={current ? 'Sửa hóa đơn thu hộ' : 'Thêm hóa đơn thu hộ'} wide onClose={() => setModal(null)} onConfirm={save}>
          <FormGrid>
            <SelectField label="Hộ gia đình" name="householdId" value={form.householdId}
              options={households.map((h) => [String(h.id), `${h.householdCode}, ${h.apartmentNumber}, ${h.ownerName}`])} />
            <SelectField label="Dịch vụ" name="serviceType" value={form.serviceType} options={SERVICE_OPTIONS} />
            <Field label="Tháng" name="billingMonth" type="number" min={1} max={12} value={form.billingMonth} required />
            <Field label="Năm" name="billingYear" type="number" value={form.billingYear} required />
            <Field label="Chỉ số trước" name="previousIndex" type="number" min={0} value={form.previousIndex} />
            <Field label="Chỉ số hiện tại" name="currentIndex" type="number" min={0} value={form.currentIndex} />
            <Field label="Thành tiền (đ)" name="totalAmount" type="number" step="1000" value={form.totalAmount} />
            <Field label="Nhà cung cấp" name="providerName" value={form.providerName} />
            <TextArea label="Ghi chú" name="note" value={form.note} />
          </FormGrid>
          {busy && <div className="hint" style={{ marginTop: 12 }}>Đang lưu…</div>}
        </Modal>
      )}
    </>
  )
}