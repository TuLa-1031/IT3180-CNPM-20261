import { useEffect, useState } from 'react'
import { Badge, Empty, FilterSelect, PageHead, TableFoot, Toolbar } from '../components/ui'
import { householdsApi, residentsApi, residenceChangesApi } from '../features/households/api'
import { RESIDENCE_CHANGE_TYPE_OPTIONS } from '../features/households/constants'
import { CHANGE_TYPE, date } from '../lib/format'

export default function Changes() {
  const [search, setSearch] = useState('')
  const [type, setType] = useState('')
  const [rows, setRows] = useState([])
  const [residents, setResidents] = useState([])
  const [households, setHouseholds] = useState([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const resident = (id) => residents.find((r) => r.id === id)
  const household = (id) => households.find((h) => h.id === id)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      residenceChangesApi.list({ changeType: type, q: search.trim() }),
      residenceChangesApi.list({}),
      residentsApi.list({}),
      householdsApi.list({})
    ])
      .then(([changes, allChanges, residentRows, householdRows]) => {
        if (active) {
          setRows(changes)
          setTotal(allChanges.length)
          setResidents(residentRows)
          setHouseholds(householdRows)
        }
      })
      .catch((requestError) => {
        if (active) {
          setRows([])
          setTotal(0)
          setResidents([])
          setHouseholds([])
          setError(requestError.message || 'Không tải được dữ liệu biến động')
        }
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [type, search, retry])

  return (
    <>
      <PageHead title="Biến đổi nhân khẩu" sub="Theo dõi tạm trú, tạm vắng và biến động cư dân" />
      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm cư dân, mã hộ, CCCD, địa chỉ…"
          filter={<FilterSelect label="Lọc loại biến đổi" value={type} onChange={setType}
            options={RESIDENCE_CHANGE_TYPE_OPTIONS} />} />
        <div className="table-wrap">
          <table className="data">
            <thead><tr><th>Cư dân</th><th>Căn hộ</th><th>Loại biến đổi</th><th>Từ ngày</th><th>Đến ngày</th><th>Địa chỉ liên quan</th><th>Lý do</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={7} role="status">Đang tải dữ liệu biến động…</td></tr>
                : error ? <tr><td colSpan={7} role="alert">{error} <button className="mini-btn" onClick={() => setRetry((value) => value + 1)}>Thử lại</button></td></tr>
                  : rows.length ? rows.map((c) => {
                const meta = CHANGE_TYPE[c.changeType] || [c.changeType, 'gray']
                return (
                  <tr key={c.id}>
                    <td className="cell-main">{resident(c.residentId)?.fullName || '—'}</td>
                    <td>{household(c.householdId)?.apartmentNumber || '—'}</td>
                    <td><Badge text={meta[0]} tone={meta[1]} /></td>
                    <td>{date(c.startDate)}</td><td>{date(c.endDate)}</td>
                    <td>{c.destinationOrOrigin || '—'}</td>
                    <td className="muted">{c.reason || '—'}</td>
                  </tr>
                )
              }) : <tr><td colSpan={7}><Empty title="Chưa có biến động nào" hint="Thử thay đổi từ khóa hoặc bộ lọc." /></td></tr>}
            </tbody>
          </table>
        </div>
        <TableFoot shown={rows.length} total={total} />
      </section>
    </>
  )
}
