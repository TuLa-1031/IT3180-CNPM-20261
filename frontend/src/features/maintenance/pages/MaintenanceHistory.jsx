import { useCallback, useEffect, useMemo, useState } from 'react'
import { useApp } from '../../../App'
import { Badge, Empty, FilterSelect, PageHead, TableFoot, Toolbar } from '../../../components/ui'
import { date, datetime } from '../../../lib/format'
import { equipmentApi, taskApi, technicianApi } from '../api'

const ACCEPT_FILTER_OPTIONS = [
  ['', 'Tất cả công việc đã xong'],
  ['ACCEPTED', 'Đã nghiệm thu'],
  ['UNACCEPTED', 'Chờ nghiệm thu']
]

export default function MaintenanceHistory() {
  const { user, notify } = useApp()
  const canManage = user?.role === 'ADMIN' || user?.role === 'MANAGER'

  const [rows, setRows] = useState([])
  const [equipments, setEquipments] = useState([])
  const [technicians, setTechnicians] = useState([])
  const [acceptFilter, setAcceptFilter] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [savingId, setSavingId] = useState(null)

  const loadData = useCallback(async (signal) => {
    setLoading(true)
    setError(null)
    try {
      const [doneTasks, equipmentItems, techItems] = await Promise.all([
        taskApi.list({ status: 'DONE' }),
        equipmentApi.list(),
        canManage ? technicianApi.list() : Promise.resolve([])
      ])
      if (!signal?.aborted) {
        setRows(doneTasks)
        setEquipments(equipmentItems)
        setTechnicians(techItems)
      }
    } catch (err) {
      if (!signal?.aborted) {
        setRows([])
        setError(err.message || 'Không tải được lịch sử bảo trì')
      }
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }, [canManage])

  useEffect(() => {
    const controller = { aborted: false }
    loadData(controller)
    return () => { controller.aborted = true }
  }, [loadData])

  const equipmentMap = useMemo(() => {
    const map = new Map()
    equipments.forEach((eq) => map.set(eq.id, eq))
    return map
  }, [equipments])

  const technicianMap = useMemo(() => {
    const map = new Map()
    technicians.forEach((tech) => map.set(tech.id, tech))
    return map
  }, [technicians])

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    return rows.filter((item) => {
      if (acceptFilter === 'ACCEPTED' && !item.acceptedAt) return false
      if (acceptFilter === 'UNACCEPTED' && item.acceptedAt) return false
      if (!q) return true
      const eq = equipmentMap.get(item.equipmentId)
      const tech = technicianMap.get(item.technicianId)
      return [item.title, item.result, eq?.name, tech?.fullName]
        .some((v) => String(v || '').toLowerCase().includes(q))
    })
  }, [rows, acceptFilter, search, equipmentMap, technicianMap])

  const handleAccept = async (item) => {
    if (savingId) return
    if (!window.confirm(`Nghiệm thu công việc "${item.title}"?`)) return
    setSavingId(item.id)
    try {
      await taskApi.action('accept', item.id)
      notify('Đã nghiệm thu công việc')
      await loadData()
    } catch (err) {
      notify(err.message || 'Không thể nghiệm thu công việc', 'err')
    } finally {
      setSavingId(null)
    }
  }

  return (
    <>
      <PageHead
        title="Lịch sử bảo trì"
        sub="Theo dõi các công việc đã hoàn thành và nghiệm thu"
      />

      <section className="card">
        <Toolbar
          value={search}
          onChange={setSearch}
          placeholder="Tìm theo thiết bị, công việc, kỹ thuật hoặc kết quả…"
          filter={(
            <FilterSelect
              label="Lọc nghiệm thu"
              value={acceptFilter}
              onChange={setAcceptFilter}
              options={ACCEPT_FILTER_OPTIONS}
            />
          )}
        />

        {error && (
          <div className="empty">
            <p>{error}</p>
            <div className="hint" style={{ marginBottom: 12 }}>Kiểm tra kết nối máy chủ rồi thử lại.</div>
            <button className="btn btn-primary" onClick={() => loadData()}>Thử lại</button>
          </div>
        )}

        {!error && loading && (
          <div className="loading">Đang tải lịch sử bảo trì…</div>
        )}

        {!error && !loading && (
          <>
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Thiết bị</th>
                    <th>Việc</th>
                    <th>Kỹ thuật</th>
                    <th>Ngày xong</th>
                    <th>Người nghiệm thu</th>
                    {canManage && <th className="num">Thao tác</th>}
                  </tr>
                </thead>
                <tbody>
                  {filtered.length ? filtered.map((item) => {
                    const eq = equipmentMap.get(item.equipmentId)
                    const tech = technicianMap.get(item.technicianId)
                    return (
                      <tr key={item.id}>
                        <td>
                          {eq ? eq.name : `TB-${item.equipmentId}`}
                          <div className="cell-sub"><span className="code">TB-{item.equipmentId}</span></div>
                        </td>
                        <td className="cell-main">
                          {item.title}
                          {item.result && <div className="cell-sub">{item.result}</div>}
                        </td>
                        <td>{tech ? tech.fullName : (item.technicianId ? `KTV #${item.technicianId}` : '—')}</td>
                        <td>{date(item.endDate)}</td>
                        <td>
                          {item.acceptedAt ? (
                            <>
                              <Badge text="Đã nghiệm thu" tone="green" />
                              <div className="cell-sub">
                                {item.acceptedBy ? `QL #${item.acceptedBy} · ` : ''}{datetime(item.acceptedAt)}
                              </div>
                            </>
                          ) : (
                            <Badge text="Chờ nghiệm thu" tone="gold" />
                          )}
                        </td>
                        {canManage && (
                          <td>
                            <div className="row-actions">
                              {!item.acceptedAt && (
                                <button
                                  className="mini-btn"
                                  disabled={savingId === item.id}
                                  onClick={() => handleAccept(item)}
                                >
                                  {savingId === item.id ? 'Đang xử lý…' : 'Nghiệm thu'}
                                </button>
                              )}
                            </div>
                          </td>
                        )}
                      </tr>
                    )
                  }) : (
                    <tr>
                      <td colSpan={canManage ? 6 : 5}>
                        <Empty
                          title="Chưa có lịch sử bảo trì"
                          hint="Các công việc đã hoàn thành sẽ xuất hiện tại đây."
                        />
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <TableFoot shown={filtered.length} total={rows.length} />
          </>
        )}
      </section>
    </>
  )
}
