import { useCallback, useEffect, useMemo, useState } from 'react'
import { Empty, FilterSelect, PageHead, StatusBadge, TableFoot, Toolbar } from '../../../components/ui'
import { date } from '../../../lib/format'
import { equipmentApi, scheduleApi } from '../api'

const FREQUENCY_LABELS = {
  MONTHLY: 'Hàng tháng',
  QUARTERLY: 'Hàng quý',
  HALF_YEARLY: '6 tháng',
  YEARLY: 'Hàng năm'
}

export default function ScheduleList() {
  const [rows, setRows] = useState([])
  const [equipments, setEquipments] = useState([])
  const [equipmentId, setEquipmentId] = useState('')
  const [search, setSearch] = useState('')
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const loadData = useCallback(async (signal) => {
    setLoading(true)
    setError(null)
    try {
      const [scheduleItems, allSchedules, equipmentItems] = await Promise.all([
        scheduleApi.list({ equipmentId }),
        scheduleApi.list({}),
        equipmentApi.list()
      ])
      if (!signal?.aborted) {
        setRows(scheduleItems)
        setTotal(allSchedules.length)
        setEquipments(equipmentItems)
      }
    } catch (err) {
      if (!signal?.aborted) {
        setRows([])
        setTotal(0)
        setError(err.message || 'Không tải được danh sách lịch bảo trì')
      }
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }, [equipmentId])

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

  const equipmentOptions = useMemo(() => [
    ['', 'Tất cả thiết bị'],
    ...equipments.map((eq) => [String(eq.id), `TB-${eq.id} · ${eq.name}`])
  ], [equipments])

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return rows
    return rows.filter((item) => {
      const eq = equipmentMap.get(item.equipmentId)
      const eqName = eq?.name?.toLowerCase() || ''
      const note = item.note?.toLowerCase() || ''
      const freq = (FREQUENCY_LABELS[item.frequency] || item.frequency || '').toLowerCase()
      return eqName.includes(q) || note.includes(q) || freq.includes(q)
    })
  }, [rows, search, equipmentMap])

  return (
    <>
      <PageHead
        title="Lịch bảo trì"
        sub="Lịch bảo trì định kỳ theo thiết bị trong chung cư"
      />

      <section className="card">
        <Toolbar
          value={search}
          onChange={setSearch}
          placeholder="Tìm theo tên thiết bị, tần suất hoặc ghi chú…"
          filter={(
            <FilterSelect
              label="Lọc thiết bị"
              value={equipmentId}
              onChange={setEquipmentId}
              options={equipmentOptions}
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
          <div className="loading">Đang tải lịch bảo trì…</div>
        )}

        {!error && !loading && (
          <>
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Thiết bị</th>
                    <th>Ngày</th>
                    <th>Tần suất</th>
                    <th>Trạng thái</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.length ? filtered.map((item) => {
                    const eq = equipmentMap.get(item.equipmentId)
                    return (
                      <tr key={item.id}>
                        <td className="cell-main">
                          {eq ? `${eq.name}` : `TB-${item.equipmentId}`}
                          <div className="cell-sub">
                            <span className="code">TB-{item.equipmentId}</span>
                            {item.note ? ` · ${item.note}` : ''}
                          </div>
                        </td>
                        <td>{date(item.plannedDate)}</td>
                        <td>{FREQUENCY_LABELS[item.frequency] || item.frequency || '—'}</td>
                        <td><StatusBadge value={item.status} /></td>
                      </tr>
                    )
                  }) : (
                    <tr>
                      <td colSpan={4}>
                        <Empty
                          title="Chưa có lịch bảo trì"
                          hint="Thử thay đổi từ khóa tìm kiếm hoặc bộ lọc thiết bị."
                        />
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <TableFoot shown={filtered.length} total={total} />
          </>
        )}
      </section>
    </>
  )
}
