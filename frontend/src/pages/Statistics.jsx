import { useEffect, useState } from 'react'
import { Empty, PageHead, Stat } from '../components/ui'
import { money, num, statusMeta } from '../lib/format'
import { statsApi } from '../features/reports/api'

function Bars({ items, color = '#5B86E5' }) {
  const max = Math.max(1, ...items.map((item) => Number(item.value || 0)))
  return (
    <div className="bar-chart">
      {items.map((item) => (
        <div className="bar-col" key={item.label}>
          <div className="bar-stack">
            <div className="bar" style={{
              height: Math.max(4, Math.round(Number(item.value || 0) / max * 150)),
              background: `linear-gradient(180deg,${color},${color}aa)`
            }} title={item.title || `${item.label}: ${item.value}`} />
          </div>
          <div className="bar-label">{item.label}</div>
        </div>
      ))}
    </div>
  )
}

function CountRow({ label, value, tone = 'blue' }) {
  const colors = {
    blue: 'var(--moon)', moon: 'var(--moon)',
    green: 'var(--success)', success: 'var(--success)',
    red: 'var(--danger)', danger: 'var(--danger)',
    gold: 'var(--gold)', gray: 'var(--text-faint)'
  }
  return (
    <div className="list-row">
      <span className="dot" style={{ background: colors[tone] || 'var(--moon)' }} />
      <div className="lr-main">{label}</div>
      <div className="lr-val">{num(value)}</div>
    </div>
  )
}

export default function Statistics() {
  const [overview, setOverview] = useState(null)
  const [revenue, setRevenue] = useState(null)
  const [debts, setDebts] = useState(null)
  const [feedbacks, setFeedbacks] = useState(null)
  const [maintenance, setMaintenance] = useState(null)
  const [residents, setResidents] = useState(null)
  const [state, setState] = useState('loading')
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    setState('loading')
    setError('')
    Promise.all([
      statsApi.overview(),
      statsApi.revenue(),
      statsApi.debts(),
      statsApi.feedbacks(),
      statsApi.maintenance(),
      statsApi.residents()
    ])
      .then(([nextOverview, nextRevenue, nextDebts, nextFeedbacks, nextMaintenance, nextResidents]) => {
        if (!active) return
        setOverview(nextOverview)
        setRevenue(nextRevenue)
        setDebts(nextDebts)
        setFeedbacks(nextFeedbacks)
        setMaintenance(nextMaintenance)
        setResidents(nextResidents)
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
        <PageHead title="Thống kê" sub="Đang tải số liệu…" />
        <section className="card"><Empty title="Đang tải số liệu…" /></section>
      </>
    )
  }

  if (state === 'error') {
    return (
      <>
        <PageHead title="Thống kê" sub="Tổng hợp thu phí, phản ánh và bảo trì" />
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

  const rate = overview.totalDue
    ? Math.min(100, Math.round(Number(overview.totalPaid) / Number(overview.totalDue) * 100))
    : 0
  const revenueBars = (revenue.months || []).map((item) => ({
    label: `T${item.month}`,
    value: item.paid,
    title: `Tháng ${item.month}: đã thu ${money(item.paid)} / phải thu ${money(item.due)}`
  }))
  const statusCounts = Object.fromEntries((feedbacks.byStatus || []).map((item) => [item.status, item.count]))
  const quarterBars = (feedbacks.byQuarter || []).map((item) => ({
    label: `Q${item.quarter}`,
    value: item.count,
    title: `Quý ${item.quarter}: ${item.count} phản ánh`
  }))

  return (
    <>
      <PageHead title="Thống kê" sub={`Tổng hợp năm ${overview.year} theo khoản thu, phản ánh và bảo trì`} />

      <div className="grid grid-4" style={{ marginBottom: 18 }}>
        <Stat icon="wallet" tone="green" label="Tổng đã thu" value={money(overview.totalPaid)}
          note={`${num(overview.unpaidPayments)} phiếu chưa đủ`} />
        <Stat icon="stats" tone="blue" label="Tỷ lệ thu" value={`${rate}%`}
          note={`${money(overview.totalDue)} phải thu`} />
        <Stat icon="clock" tone="red" label="Còn phải thu" value={money(overview.totalDebt)}
          note="Tổng công nợ hiện tại" noteTone="down" />
        <Stat icon="home" tone="gold" label="Hộ gia đình" value={num(residents.households)}
          note={`${num(residents.residents)} nhân khẩu`} />
      </div>

      <div className="grid grid-2">
        <section className="card">
          <div className="card-head">
            <div><h3>Doanh thu theo tháng</h3><p>Số tiền đã thu trong năm {revenue.year}</p></div>
          </div>
          <div className="card-body">
            <Bars items={revenueBars} />
            <div className="muted" style={{ fontSize: 12, marginTop: 8 }}>
              Tổng đã thu {money(revenue.totalPaid)} / {money(revenue.totalDue)}
            </div>
          </div>
        </section>

        <section className="card">
          <div className="card-head">
            <div><h3>Công nợ theo khoản thu</h3><p>Các khoản còn phải thu</p></div>
          </div>
          <div className="card-body" style={{ paddingTop: 6, paddingBottom: 6 }}>
            {(!debts.items || debts.items.length === 0) && (
              <Empty title="Không còn công nợ" hint="Tất cả khoản thu đã được thanh toán." />
            )}
            {(debts.items || []).slice(0, 8).map((item) => (
              <div className="list-row" key={item.feeId}>
                <span className="dot" style={{ background: 'var(--danger)' }} />
                <div>
                  <div className="lr-main">{item.feeName}</div>
                  <div className="lr-sub">{item.feeCode || `Khoản thu #${item.feeId}`}</div>
                </div>
                <div className="lr-val">{money(item.debt)}</div>
              </div>
            ))}
          </div>
        </section>
      </div>

      <div className="grid grid-2" style={{ marginTop: 18 }}>
        <section className="card">
          <div className="card-head">
            <div><h3>Phản ánh theo trạng thái</h3><p>Năm {feedbacks.year}{feedbacks.quarter ? ` · Quý ${feedbacks.quarter}` : ''}</p></div>
          </div>
          <div className="card-body" style={{ paddingTop: 6, paddingBottom: 6 }}>
            {['NEW', 'IN_PROGRESS', 'RESOLVED', 'REJECTED'].map((status) => {
              const [label, tone] = statusMeta(status)
              return (
                <div className="list-row" key={status}>
                  <span className="dot" style={{ background: `var(--${tone === 'gold' ? 'gold' : tone === 'red' ? 'danger' : tone === 'green' ? 'success' : 'moon'})` }} />
                  <div className="lr-main">{label}</div>
                  <div className="lr-val">{num(statusCounts[status] || 0)}</div>
                </div>
              )
            })}
            <div style={{ marginTop: 14 }}>
              <Bars items={quarterBars} color="#7C6FE8" />
            </div>
          </div>
        </section>

        <section className="card">
          <div className="card-head">
            <div><h3>Bảo trì và thiết bị</h3><p>Tình trạng công việc và thiết bị</p></div>
          </div>
          <div className="card-body" style={{ paddingTop: 6, paddingBottom: 6 }}>
            <CountRow label="Việc chờ xử lý" value={maintenance.pending} tone="gold" />
            <CountRow label="Đang thực hiện" value={maintenance.inProgress} tone="moon" />
            <CountRow label="Đã hoàn thành" value={maintenance.done} tone="success" />
            <CountRow label="Đã hủy" value={maintenance.cancelled} tone="danger" />
            <div className="muted" style={{ fontSize: 12, margin: '12px 0 4px' }}>Thiết bị</div>
            <CountRow label="Đang hoạt động" value={maintenance.equipmentActive} tone="success" />
            <CountRow label="Đang bảo trì" value={maintenance.equipmentMaintenance} tone="gold" />
            <CountRow label="Đang hỏng" value={maintenance.equipmentBroken} tone="danger" />
          </div>
        </section>
      </div>

      <section className="card" style={{ marginTop: 18 }}>
        <div className="card-head">
          <div><h3>Cư dân và căn hộ</h3><p>Số hộ, nhân khẩu và tình trạng cư trú</p></div>
        </div>
        <div className="card-body" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0 32px' }}>
          <div>
            <CountRow label="Tổng số hộ" value={residents.households} tone="moon" />
            <CountRow label="Hộ đang hoạt động" value={residents.activeHouseholds} tone="success" />
            <CountRow label="Hộ đã chuyển đi" value={residents.movedOutHouseholds} tone="gray" />
          </div>
          <div>
            <CountRow label="Tổng nhân khẩu" value={residents.residents} tone="moon" />
            <CountRow label="Thường trú" value={residents.permanent} tone="success" />
            <CountRow label="Tạm trú" value={residents.temporaryResidence} tone="gold" />
            <CountRow label="Tạm vắng" value={residents.temporaryAbsence} tone="gray" />
          </div>
        </div>
      </section>
    </>
  )
}
