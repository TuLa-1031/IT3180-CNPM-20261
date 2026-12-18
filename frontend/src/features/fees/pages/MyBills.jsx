import { useCallback, useEffect, useState } from 'react'
import { Empty, Field, FormGrid, KV, PageHead, SelectField, StatusBadge, TextArea } from '../../../components/ui'
import { Modal } from '../../../components/Modal'
import { datetime, money, SERVICE_TYPE } from '../../../lib/format'
import { useApp } from '../../../App'
import { householdsMe, paymentsApi, utilityBillsApi } from '../api'

const METHOD_OPTIONS = [['CASH', 'Tiền mặt'], ['BANK_TRANSFER', 'Chuyển khoản']]

const outstandingOf = (payment) => Math.max(0, Number(payment?.amountDue || 0) - Number(payment?.amountPaid || 0))

export default function MyBills() {
  const { notify } = useApp()
  const [household, setHousehold] = useState(null)
  const [payments, setPayments] = useState([])
  const [bills, setBills] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [modal, setModal] = useState(null)
  const [receipt, setReceipt] = useState(null)
  const [transactions, setTransactions] = useState([])
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const home = await householdsMe()
      const [paymentRows, billRows] = await Promise.all([
        paymentsApi.list({ householdId: home.id }),
        utilityBillsApi.list({ householdId: home.id })
      ])
      setHousehold(home)
      setPayments(paymentRows)
      setBills(billRows)
    } catch (err) {
      setError(err.message || 'Không tải được hóa đơn của hộ bạn')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  useEffect(() => {
    if (!modal?.id) return undefined
    let active = true
    paymentsApi.transactions(modal.id)
      .then((rows) => { if (active) setTransactions(rows) })
      .catch((err) => {
        if (active) setTransactions([])
        notify(err.message || 'Không tải được lịch sử giao dịch', 'err')
      })
    return () => { active = false }
  }, [modal, notify])

  const selected = modal?.id ? payments.find((payment) => payment.id === modal.id) : null

  const openModal = (type, payment) => {
    setTransactions([])
    setModal({ type, id: payment.id })
  }

  const pay = async (data) => {
    const amount = Number(data.amount || 0)
    if (!(amount > 0)) { notify('Số tiền nộp phải lớn hơn 0', 'err'); return false }
    setBusy(true)
    try {
      await paymentsApi.createTransaction(modal.id, {
        amount,
        method: data.paymentMethod,
        note: String(data.note || '').trim()
      })
      notify(`Đã ghi nhận ${money(amount)}, chờ ban quản lý duyệt`)
      await load()
      return true
    } catch (err) {
      notify(err.message || 'Nộp tiền thất bại', 'err')
      return false
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHead title="Hóa đơn của tôi"
        sub={household ? `Phiếu thu và hóa đơn dịch vụ của hộ ${household.householdCode}` : 'Phiếu thu và hóa đơn dịch vụ của hộ gia đình bạn'} />

      {loading && <section className="card"><div className="loading">Đang tải hóa đơn…</div></section>}

      {!loading && error && (
        <section className="card">
          <div className="empty">
            <p>{error}</p>
            <div className="hint" style={{ marginBottom: 12 }}>Kiểm tra kết nối máy chủ rồi thử lại.</div>
            <button className="btn btn-primary" type="button" onClick={load}>Thử lại</button>
          </div>
        </section>
      )}

      {!loading && !error && (
        <>
          <section className="card">
            <div className="card-head">
              <div><h3>Phiếu thu</h3><p>Các khoản phí và đóng góp của hộ gia đình</p></div>
            </div>
            {payments.length ? (
              <div className="table-wrap">
                <table className="data">
                  <thead><tr>
                    <th>Khoản thu</th><th className="num">Phải nộp</th><th className="num">Đã nộp</th>
                    <th className="num">Còn thiếu</th><th>Trạng thái</th><th className="num">Thao tác</th>
                  </tr></thead>
                  <tbody>
                    {payments.map((payment) => (
                      <tr key={payment.id}>
                        <td className="cell-main">{payment.feeName || '—'}
                          <div className="cell-sub">Phiếu #{payment.id}</div></td>
                        <td className="num">{money(payment.amountDue)}</td>
                        <td className="num">{money(payment.amountPaid)}</td>
                        <td className="num" style={{ fontWeight: 600 }}>{money(outstandingOf(payment))}</td>
                        <td><StatusBadge value={payment.status} /></td>
                        <td><div className="row-actions">
                          {outstandingOf(payment) > 0 && (
                            <button className="mini-btn accent" type="button" onClick={() => openModal('pay', payment)}>
                              Nộp tiền
                            </button>
                          )}
                          <button className="mini-btn" type="button" onClick={() => openModal('history', payment)}>
                            Lịch sử
                          </button>
                        </div></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : <Empty title="Chưa có phiếu thu" hint="Phiếu thu sẽ xuất hiện khi ban quản lý phát hành khoản phí." />}
          </section>

          <section className="card" style={{ marginTop: 18 }}>
            <div className="card-head">
              <div><h3>Hóa đơn điện, nước, internet</h3><p>Hóa đơn thu hộ của hộ gia đình</p></div>
            </div>
            {bills.length ? (
              <div className="table-wrap">
                <table className="data">
                  <thead><tr>
                    <th>Dịch vụ</th><th>Kỳ</th><th className="num">Tiêu thụ</th><th className="num">Thành tiền</th>
                    <th>Nhà cung cấp</th><th>Trạng thái</th>
                  </tr></thead>
                  <tbody>
                    {bills.map((bill) => (
                      <tr key={bill.id}>
                        <td className="cell-main">{SERVICE_TYPE[bill.serviceType]?.[0] || bill.serviceType}</td>
                        <td>{bill.billingMonth}/{bill.billingYear}</td>
                        <td className="num">{bill.usageAmount}</td>
                        <td className="num" style={{ fontWeight: 600 }}>{money(bill.totalAmount)}</td>
                        <td>{bill.providerName || '—'}</td>
                        <td><StatusBadge value={bill.paymentStatus} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : <Empty title="Chưa có hóa đơn dịch vụ" hint="Hóa đơn điện, nước, internet sẽ xuất hiện khi đơn vị cung cấp gửi thông báo." />}
          </section>
        </>
      )}

      {modal?.type === 'pay' && selected && (
        <Modal title="Nộp tiền" confirmText="Xác nhận nộp" onClose={() => setModal(null)} onConfirm={pay}>
          <KV pairs={[
            ['Khoản thu', selected.feeName || '—'],
            ['Phải nộp', money(selected.amountDue)],
            ['Đã nộp', money(selected.amountPaid)],
            ['Còn thiếu', money(outstandingOf(selected))]
          ]} />
          <FormGrid>
            <Field label="Số tiền nộp (đ)" name="amount" type="number" step="1000"
              value={outstandingOf(selected) || ''} required />
            <SelectField label="Phương thức" name="paymentMethod" value="CASH" options={METHOD_OPTIONS} />
            <TextArea label="Ghi chú" name="note" value="" />
          </FormGrid>
          {busy && <div className="hint" style={{ marginTop: 12 }}>Đang xử lý…</div>}
        </Modal>
      )}

      {modal?.type === 'history' && selected && (
        <Modal title="Lịch sử giao dịch" confirmText="Đóng" onClose={() => setModal(null)}>
          <KV pairs={[
            ['Khoản thu', selected.feeName || '—'],
            ['Phải nộp', money(selected.amountDue)],
            ['Đã nộp', money(selected.amountPaid)],
            ['Trạng thái', <StatusBadge value={selected.status} />]
          ]} />
          <div className="hint" style={{ margin: '14px 0 8px' }}>Các lần nộp tiền</div>
          {transactions.length ? (
            <div className="table-wrap">
              <table className="data">
                <thead><tr>
                  <th>Ngày</th><th className="num">Số tiền</th><th>Phương thức</th><th>Trạng thái</th>
                  <th>Mã giao dịch</th><th className="num">Biên lai</th>
                </tr></thead>
                <tbody>
                  {transactions.map((txn) => (
                    <tr key={txn.id}>
                      <td>{datetime(txn.paidAt)}</td>
                      <td className="num">{money(txn.amount)}</td>
                      <td>{txn.method === 'BANK_TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'}</td>
                      <td><StatusBadge value={txn.status} /></td>
                      <td className="cell-sub">{txn.transactionCode || '—'}</td>
                      <td>
                        <button className="mini-btn" type="button"
                          onClick={() => { setReceipt({ txn, payment: selected }); setModal(null) }}>
                          Xem biên lai
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : <div className="hint">Chưa có giao dịch nào.</div>}
        </Modal>
      )}

      {receipt && (
        <Modal title="Biên lai thanh toán" confirmText="Đóng"
          onClose={() => setReceipt(null)} onConfirm={() => setReceipt(null)}>
          <div style={{ textAlign: 'center', marginBottom: 14 }}>
            <div className="hero-eyebrow">BLUEMOON · BIÊN LAI THANH TOÁN</div>
            <h3 style={{ margin: '6px 0 0' }}>{receipt.txn.transactionCode || `Giao dịch #${receipt.txn.id}`}</h3>
          </div>
          <KV pairs={[
            ['Hộ gia đình', household ? `${household.householdCode} · ${household.apartmentNumber}` : '—'],
            ['Khoản thu', receipt.payment?.feeName || '—'],
            ['Số tiền', money(receipt.txn.amount)],
            ['Phương thức', receipt.txn.method === 'BANK_TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'],
            ['Ngày nộp', datetime(receipt.txn.paidAt)],
            ['Trạng thái', <StatusBadge value={receipt.txn.status} />],
            ['Người ghi nhận', receipt.txn.recordedBy ? `Người dùng #${receipt.txn.recordedBy}` : '—'],
            ['Người duyệt', receipt.txn.approvedBy ? `Người dùng #${receipt.txn.approvedBy}` : '—'],
            ['Thời điểm duyệt', datetime(receipt.txn.approvedAt)],
            ['Ghi chú', receipt.txn.note || '—']
          ]} />
        </Modal>
      )}
    </>
  )
}
