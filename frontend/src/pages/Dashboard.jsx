import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Icon } from '../components/Icons'
import { Empty, PageHead, Stat } from '../components/ui'
import { datetime, money, num } from '../lib/format'
import { statsApi } from '../features/reports/api'
import { paymentsApi } from '../features/fees/api'

function DebtProgress({ items }) {
  if (!items.length) {
    return <Empty title="Không còn công nợ" hint="Tất cả hóa đơn đã được thanh toán." />
  }
  return items.slice(0, 5).map((item) => {
    const due = Number(item.due || 0)
    const paid = Number(item.paid || 0)
    const pct = due ? Math.round(paid / due * 100) : 0
    return (
      <div key={item.feeId} style={{ marginBottom: 16 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 12, marginBottom: 6 }}>
          <span style={{ fontSize: 12.5, fontWeight: 600 }}>{item.feeName}</span>
          <span className="tabular" style={{ fontSize: 12, color: 'var(--text-muted)' }}>{pct}%</span>
        </div>
        <div className="progress-line"><span style={{ width: `${pct}%` }} /></div>
        <div style={{ fontSize: 12, color: 'var(--text-faint)', marginTop: 4 }}>
          {money(paid)} / {money(due)} · còn {money(item.debt)}
        </div>
      </div>
    )
  })
}

function RevenueChart({ months }) {
  const max = Math.max(1, ...months.map((item) => Number(item.paid || 0)))
  return (
    <div className="bar-chart">
      {months.map((item) => (
        <div className="bar-col" key={item.month}>
          <div className="bar-stack">
            <div className="bar" style={{
              height: Math.max(4, Math.round(Number(item.paid || 0) / max * 150)),
              background: 'linear-gradient(180deg,var(--moon),#8aa8ef)'
            }} title={`Tháng ${item.month}: ${money(item.paid)}`} />
          </div>
          <div className="bar-label">{item.month}</div>
        </div>
      ))}
    </div>
  )
}

export default function Dashboard() {
  const navigate = useNavigate()
  const [overview, setOverview] = useState(null)
  const [revenue, setRevenue] = useState(null)
  const [debts, setDebts] = useState(null)
  const [recent, setRecent] = useState([])
  const [state, setState] = useState('loading')
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    setState('loading')
    setError('')
    Promise.all([statsApi.overview(), statsApi.revenue(), statsApi.debts(), paymentsApi.list({})])
      .then(([nextOverview, nextRevenue, nextDebts, payments]) => {
        if (!active) return
        setOverview(nextOverview)
        setRevenue(nextRevenue)
        setDebts(nextDebts)
        setRecent(payments)
        setState('ready')
      })
      .catch((err) => {
        if (active) {
          setError(err.message || 'Không tải được số liệu')
          setState('error')
        }
      })
    return () => { active = false }
  }, [retry])

  if (state === 'loading') {
    return (
      <>
        <PageHead title="Tổng quan" sub="Đang tải số liệu…" />
        <section className="card"><Empty title="Đang tải số liệu…" /></section>
      </>
    )
  }

  if (state === 'error') {
    return (
      <>
        <PageHead title="Tổng quan" sub="Tình hình thu phí và hộ gia đình" />
        <section className="card">
          <Empty title="Không tải được số liệu" hint={error} />
          <div style={{ textAlign: 'center', paddingBottom: 18 }}>
            <button className="btn btn-ghost" type="button" onClick={() => setRetry((value) => value + 1)}>
              Thử lại
            </button>
          </div>
        </section>
      </>
    )
  }

  const rate = overview.currentMonthDue
    ? Math.min(100, Math.round(Number(overview.currentMonthPaid) / Number(overview.currentMonthDue) * 100))
    : 0
  const recentPayments = [...recent]
    .filter((payment) => payment.paymentDate)
    .sort((a, b) => String(b.paymentDate).localeCompare(String(a.paymentDate)))
    .slice(0, 5)

  return (
    <>
      <PageHead title="Tổng quan" sub={`Tình hình thu phí và hộ gia đình kỳ ${overview.month}/${overview.year}`} />
      <div className="grid grid-hero" style={{ marginBottom: 18 }}>
        <section className="hero" data-enter>
          <div className="hero-copy">
            <div className="hero-eyebrow"><Icon name="moon" size={14} />Báo cáo kỳ {overview.month}/{overview.year}</div>
            <h2 className="hero-title">Tình hình thu phí<br />kỳ {overview.month}/{overview.year}</h2>
            <p className="hero-text">
              Đã thu {money(overview.currentMonthPaid)} trong tổng số {money(overview.currentMonthDue)}.
              {' '}Còn {overview.unpaidPayments} phiếu chưa nộp đủ.
            </p>
            <div className="hero-actions">
              <button className="btn btn-gold" onClick={() => navigate('/payments')}><Icon name="wallet" size={16} />Thu phí</button>
              <button className="btn btn-ghost" onClick={() => navigate('/fees')}><Icon name="plus" size={16} />Tạo khoản thu</button>
            </div>
          </div>
          <div className="ring-wrap">
            <div className="ring" style={{ '--pct': rate }}>
              <div className="ring-inner"><div className="ring-num">{rate}<small>%</small></div><div className="ring-label">Tỷ lệ thu</div></div>
            </div>
            <div className="ring-caption">{money(overview.currentMonthPaid)} / {money(overview.currentMonthDue)}</div>
          </div>
        </section>

        <div className="grid" style={{ gridTemplateColumns: '1fr', gap: 14 }}>
          <Stat icon="home" tone="blue" label="Hộ gia đình" value={num(overview.households)}
            note={`${num(overview.residents)} nhân khẩu`} />
          <Stat icon="checkCircle" tone="green" label="Đã thu kỳ này" value={money(overview.currentMonthPaid)}
            note={`Tỷ lệ ${rate}%`} noteTone="up" />
          <Stat icon="clock" tone="red" label="Còn phải thu" value={money(overview.totalDebt)}
            note={`${overview.unpaidPayments} phiếu chưa đủ`} noteTone="down" />
          <Stat icon="info" tone="gold" label="Phản ánh mới" value={num(overview.newFeedbacks)}
            note={`${overview.openFeedbacks} đang xử lý`} />
        </div>
      </div>

      <div className="grid grid-2">
        <section className="card">
          <div className="card-head">
            <div><h3>Công nợ theo khoản thu</h3><p>Các khoản còn phải thu, xếp theo số tiền</p></div>
            <button className="mini-btn" onClick={() => navigate('/fees')}>Xem tất cả</button>
          </div>
          <div className="card-body"><DebtProgress items={debts.items || []} /></div>
        </section>

        <section className="card">
          <div className="card-head">
            <div><h3>Doanh thu theo tháng</h3><p>Số tiền đã thu trong năm {overview.year}</p></div>
          </div>
          <div className="card-body">
            <RevenueChart months={revenue.months || []} />
          </div>
        </section>
      </div>

      <section className="card" style={{ marginTop: 18 }}>
        <div className="card-head">
          <div><h3>Phiếu thu gần đây</h3><p>Các giao dịch mới nhất được ghi nhận</p></div>
          <button className="mini-btn" onClick={() => navigate('/payments')}>Xem danh sách</button>
        </div>
        <div className="card-body" style={{ paddingTop: 6, paddingBottom: 6 }}>
          {recentPayments.length === 0 && <Empty title="Chưa có giao dịch" hint="Các phiếu thu đã nộp sẽ hiện ở đây." />}
          {recentPayments.map((payment) => {
            const color = payment.status === 'PAID' ? 'var(--success)'
              : payment.status === 'PARTIAL' ? 'var(--gold)' : 'var(--danger)'
            return (
              <div className="list-row" key={payment.id}>
                <span className="dot" style={{ background: color }} />
                <div>
                  <div className="lr-main">{payment.ownerName || payment.householdCode || '—'}</div>
                  <div className="lr-sub">{payment.feeName || '—'}, {datetime(payment.paymentDate)}</div>
                </div>
                <div className="lr-val">{money(payment.amountPaid)}</div>
              </div>
            )
          })}
        </div>
      </section>
    </>
  )
}
