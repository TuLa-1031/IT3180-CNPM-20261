import { useCallback, useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useApp } from '../App'
import { Empty, Field, FilterSelect, FormGrid, KV, PageHead, SelectField, Stat, StatusBadge, TableFoot, TextArea, Toolbar } from '../components/ui'
import { Modal } from '../components/Modal'
import { date, datetime, money } from '../lib/format'
import { feesApi, paymentsApi, transactionsApi } from '../features/fees/api'

const STATUS_OPTIONS = [
  ['', 'Tất cả trạng thái'],
  ['UNPAID', 'Chưa nộp'],
  ['PARTIAL', 'Nộp một phần'],
  ['PAID', 'Đã nộp']
]

const METHOD_OPTIONS = [['CASH', 'Tiền mặt'], ['BANK_TRANSFER', 'Chuyển khoản']]

export default function Payments() {
  const { user, notify } = useApp()
  const [params, setParams] = useSearchParams()
  const feeFilter = params.get('feeId') || ''
  const [rows, setRows] = useState([])
  const [fees, setFees] = useState([])
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [modal, setModal] = useState(null)
  const [transactions, setTransactions] = useState([])
  const [busy, setBusy] = useState(false)
  const canApprove = user?.role === 'ADMIN' || user?.role === 'ACCOUNTANT'

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const data = await paymentsApi.list({ feeId: feeFilter || undefined, status: status || undefined })
      setRows(data)
      if (!fees.length) setFees(await feesApi.list({}))
    } catch (err) {
      setRows([])
      setError(err.message || 'Không tải được danh sách phiếu thu')
    } finally {
      setLoading(false)
    }
  }, [feeFilter, status])

  useEffect(() => { load() }, [load])

  useEffect(() => {
    if (modal?.type !== 'view' || !modal.id) return
    let active = true
    paymentsApi.transactions(modal.id)
      .then((data) => { if (active) setTransactions(data) })
      .catch((err) => { if (active) setTransactions([]); notify(err.message || 'Không tải được giao dịch', 'err') })
    return () => { active = false }
  }, [modal, notify])

  const selected = modal?.id ? rows.find((p) => p.id === modal.id) : null
  const term = search.trim().toLowerCase()
  const visible = rows.filter((p) => !term || [p.ownerName, p.householdCode, p.feeName]
    .some((v) => String(v || '').toLowerCase().includes(term)))

  const due = visible.reduce((s, p) => s + Number(p.amountDue || 0), 0)
  const paid = visible.reduce((s, p) => s + Number(p.amountPaid || 0), 0)

  const collect = async (data) => {
    const amount = Number(data.amount || 0)
    if (!(amount > 0)) { notify('Số tiền thu phải lớn hơn 0', 'err'); return false }
    setBusy(true)
    try {
      await paymentsApi.createTransaction(selected.id, {
        amount,
        method: data.paymentMethod,
        note: String(data.note || '').trim()
      })
      notify(`Đã ghi nhận ${money(amount)}, chờ duyệt`)
      await load()
      return true
    } catch (err) {
      notify(err.message || 'Ghi nhận thu tiền thất bại', 'err')
      return false
    } finally {
      setBusy(false)
    }
  }

  const decide = async (transaction, action) => {
    setBusy(true)
    try {
      if (action === 'approve') await transactionsApi.approve(transaction.id)
      else await transactionsApi.reject(transaction.id)
      notify(action === 'approve' ? 'Đã duyệt giao dịch' : 'Đã từ chối giao dịch')
      const [fresh, txs] = await Promise.all([
        paymentsApi.list({ feeId: feeFilter || undefined, status: status || undefined }),
        paymentsApi.transactions(selected.id)
      ])
      setRows(fresh)
      setTransactions(txs)
    } catch (err) {
      notify(err.message || 'Xử lý giao dịch thất bại', 'err')
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHead title="Thu phí" sub="Phiếu nộp tiền của các hộ gia đình" />
      <div className="grid grid-3" style={{ marginBottom: 18 }}>
        <Stat icon="wallet" tone="gold" label="Phải thu" value={money(due)} />
        <Stat icon="checkCircle" tone="green" label="Đã nộp" value={money(paid)} />
        <Stat icon="clock" tone="red" label="Còn thiếu" value={money(due - paid)} />
      </div>

      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm chủ hộ, mã hộ, khoản thu…"
          filter={<>
            <FilterSelect label="Lọc khoản thu" value={feeFilter} onChange={(value) => {
              const next = new URLSearchParams(params)
              if (value) next.set('feeId', value); else next.delete('feeId')
              setParams(next)
            }} options={[['', 'Tất cả khoản thu']].concat(fees.map((f) => [String(f.id), f.name]))} />
            <FilterSelect label="Lọc trạng thái" value={status} onChange={setStatus} options={STATUS_OPTIONS} />
          </>} />

        {error && (
          <div className="empty">
            <p>{error}</p>
            <div className="hint" style={{ marginBottom: 12 }}>Kiểm tra kết nối máy chủ rồi thử lại.</div>
            <button className="btn btn-primary" onClick={load}>Thử lại</button>
          </div>
        )}

        {!error && loading && <div className="loading">Đang tải danh sách phiếu thu…</div>}

        {!error && !loading && (
          <>
            <div className="table-wrap">
              <table className="data">
                <thead><tr>
                  <th>Hộ gia đình</th><th>Khoản thu</th><th className="num">Phải thu</th><th className="num">Đã nộp</th>
                  <th>Ngày nộp</th><th>Phương thức</th><th>Trạng thái</th><th className="num">Thao tác</th>
                </tr></thead>
                <tbody>
                  {visible.length ? visible.map((p) => (
                    <tr key={p.id}>
                      <td className="cell-main">{p.ownerName || '—'}
                        <div className="cell-sub">{p.householdCode}</div></td>
                      <td>{p.feeName || '—'}</td>
                      <td className="num">{money(p.amountDue)}</td>
                      <td className="num" style={{ fontWeight: 600 }}>{money(p.amountPaid)}</td>
                      <td>{date(p.paymentDate)}</td>
                      <td>{p.paymentMethod === 'BANK_TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'}</td>
                      <td><StatusBadge value={p.status} /></td>
                      <td><div className="row-actions">
                        {p.status !== 'PAID' && <button className="mini-btn accent" onClick={() => setModal({ type: 'collect', id: p.id })}>Thu tiền</button>}
                        <button className="mini-btn" onClick={() => { setTransactions([]); setModal({ type: 'view', id: p.id }) }}>Chi tiết</button>
                      </div></td>
                    </tr>
                  )) : <tr><td colSpan={8}><Empty title="Không tìm thấy phiếu thu" hint="Thử thay đổi từ khóa hoặc bộ lọc." /></td></tr>}
                </tbody>
              </table>
            </div>
            <TableFoot shown={visible.length} total={rows.length} />
          </>
        )}
      </section>

      {modal?.type === 'collect' && selected && (
        <Modal title="Ghi nhận thu tiền" confirmText="Xác nhận thu" onClose={() => setModal(null)} onConfirm={collect}>
          <KV pairs={[
            ['Hộ gia đình', selected.ownerName || '—'],
            ['Khoản thu', selected.feeName || '—'],
            ['Phải thu', money(selected.amountDue)],
            ['Đã nộp', money(selected.amountPaid)]
          ]} />
          <FormGrid>
            <Field label="Số tiền thu (đ)" name="amount" type="number" step="1000"
              value={Math.max(0, Number(selected.amountDue || 0) - Number(selected.amountPaid || 0)) || ''} required />
            <SelectField label="Phương thức" name="paymentMethod" value={selected.paymentMethod || 'CASH'} options={METHOD_OPTIONS} />
            <TextArea label="Ghi chú" name="note" value={selected.note} />
          </FormGrid>
          {busy && <div className="hint" style={{ marginTop: 12 }}>Đang xử lý…</div>}
        </Modal>
      )}

      {modal?.type === 'view' && selected && (
        <Modal title="Chi tiết phiếu thu" confirmText="Đóng" onClose={() => setModal(null)}>
          <KV pairs={[
            ['Hộ gia đình', selected.ownerName || '—'],
            ['Khoản thu', selected.feeName || '—'],
            ['Phải thu', money(selected.amountDue)],
            ['Đã nộp', money(selected.amountPaid)],
            ['Ngày nộp', date(selected.paymentDate)],
            ['Phương thức', selected.paymentMethod === 'BANK_TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'],
            ['Trạng thái', <StatusBadge value={selected.status} />],
            ['Ghi chú', selected.note || '—']
          ]} />
          <div className="hint" style={{ margin: '14px 0 8px' }}>Lịch sử giao dịch</div>
          {transactions.length ? (
            <div className="table-wrap">
              <table className="data">
                <thead><tr><th>Ngày</th><th className="num">Số tiền</th><th>Phương thức</th><th>Trạng thái</th><th className="num">Thao tác</th></tr></thead>
                <tbody>
                  {transactions.map((t) => (
                    <tr key={t.id}>
                      <td>{datetime(t.paidAt)}</td>
                      <td className="num">{money(t.amount)}</td>
                      <td>{t.method === 'BANK_TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'}</td>
                      <td><StatusBadge value={t.status} /></td>
                      <td><div className="row-actions">
                        {canApprove && t.status === 'PENDING' && <>
                          <button className="mini-btn accent" disabled={busy} onClick={() => decide(t, 'approve')}>Duyệt</button>
                          <button className="mini-btn" disabled={busy} onClick={() => decide(t, 'reject')}>Từ chối</button>
                        </>}
                      </div></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : <div className="hint">Chưa có giao dịch nào.</div>}
        </Modal>
      )}
    </>
  )
}