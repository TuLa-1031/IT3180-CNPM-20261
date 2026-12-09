import { useCallback, useEffect, useState } from 'react'
import { Empty, FilterSelect, PageHead, Stat } from '../../../components/ui'
import { statusMeta } from '../../../lib/format'
import { feedbacksApi } from '../api'
import { FEEDBACK_STATUS } from '../constants'

const thisYear = new Date().getFullYear()
const currentQuarter = Math.floor(new Date().getMonth() / 3) + 1
const YEARS = [thisYear, thisYear - 1, thisYear - 2].map((y) => [String(y), `Năm ${y}`])
const QUARTERS = [1, 2, 3, 4].map((q) => [String(q), `Quý ${q}`])
const TONES = { NEW: 'blue', IN_PROGRESS: 'gold', RESOLVED: 'green', REJECTED: 'red' }
const ICONS = { NEW: 'info', IN_PROGRESS: 'clock', RESOLVED: 'check', REJECTED: 'close' }

export default function FeedbackStats({ onBack }) {
  const [year, setYear] = useState(String(thisYear))
  const [quarter, setQuarter] = useState(String(currentQuarter))
  const [stats, setStats] = useState(null)
  const [state, setState] = useState('loading')
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setState('loading')
    feedbacksApi.stats({ year, quarter })
      .then((data) => { setStats(data); setState('ready') })
      .catch((err) => { setError(err.message); setState('error') })
  }, [year, quarter])

  useEffect(() => { load() }, [load])

  // API thống kê trả byStatus dạng mảng {status, count} (dùng chung với trang /statistics).
  const counts = Object.fromEntries((stats?.byStatus || []).map((row) => [row.status, row.count]))
  const period = stats ? `Năm ${stats.year}${stats.quarter ? ` · Quý ${stats.quarter}` : ''}` : ''

  return (
    <>
      <PageHead title="Thống kê phản ánh" sub="Số phản ánh theo trạng thái trong một quý">
        <button className="btn btn-ghost" onClick={onBack}>← Quay lại danh sách</button>
      </PageHead>

      <section className="card" style={{ padding: 20 }}>
        <div style={{ display: 'flex', gap: 12, marginBottom: 16 }}>
          <FilterSelect value={year} onChange={setYear} options={YEARS} label="Chọn năm" />
          <FilterSelect value={quarter} onChange={setQuarter} options={QUARTERS} label="Chọn quý" />
        </div>

        {state === 'loading' && <Empty title="Đang tải thống kê…" />}
        {state === 'error' && (
          <>
            <Empty title="Không tải được thống kê" hint={error} />
            <div style={{ textAlign: 'center' }}><button className="btn btn-ghost" onClick={load}>Thử lại</button></div>
          </>
        )}
        {state === 'ready' && stats.total === 0 && (
          <Empty title="Chưa có phản ánh trong quý này" hint={period} />
        )}
        {state === 'ready' && stats.total > 0 && (
          <>
            <div className="grid grid-3" style={{ marginBottom: 18 }}>
              <Stat icon="stats" tone="blue" label="Tổng phản ánh" value={stats.total} note={period} />
              {FEEDBACK_STATUS.map((s) => (
                <Stat key={s} icon={ICONS[s]} tone={TONES[s]} label={statusMeta(s)[0]} value={counts[s] ?? 0} />
              ))}
            </div>
            <table className="data">
              <thead><tr><th>Trạng thái</th><th className="num">Số lượng</th><th className="num">Tỉ lệ</th></tr></thead>
              <tbody>
                {FEEDBACK_STATUS.map((s) => {
                  const count = counts[s] ?? 0
                  return (
                    <tr key={s}>
                      <td>{statusMeta(s)[0]}</td>
                      <td className="num">{count}</td>
                      <td className="num">{Math.round((count / stats.total) * 100)}%</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </>
        )}
      </section>
    </>
  )
}
