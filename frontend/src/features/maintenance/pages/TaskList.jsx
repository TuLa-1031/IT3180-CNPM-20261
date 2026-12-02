import { useCallback, useEffect, useMemo, useState } from 'react'
import { Empty, FilterSelect, PageHead, StatusBadge, TableFoot, Toolbar } from '../../../components/ui'
import { date } from '../../../lib/format'
import { equipmentApi, taskApi } from '../api'

const STATUS_OPTIONS = [
  ['', 'Tất cả trạng thái'],
  ['PENDING', 'Chờ xử lý'],
  ['IN_PROGRESS', 'Đang xử lý'],
  ['DONE', 'Hoàn thành'],
  ['CANCELLED', 'Đã hủy']
]

export default function TaskList() {
  const [rows, setRows] = useState([])
  const [equipments, setEquipments] = useState([])
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const loadData = useCallback(async (signal) => {
    setLoading(true)
    setError(null)
    try {
      const [taskItems, allTasks, equipmentItems] = await Promise.all([
        taskApi.list({ status }),
        taskApi.list({}),
        equipmentApi.list()
      ])
      if (!signal?.aborted) {
        setRows(taskItems)
        setTotal(allTasks.length)
        setEquipments(equipmentItems)
      }
    } catch (err) {
      if (!signal?.aborted) {
        setRows([])
        setTotal(0)
        setError(err.message || 'Không tải được danh sách công việc bảo trì')
      }
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }, [status])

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

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return rows
    return rows.filter((item) => {
      const eq = equipmentMap.get(item.equipmentId)
      const eqName = eq?.name?.toLowerCase() || ''
      const title = item.title?.toLowerCase() || ''
      const desc = item.description?.toLowerCase() || ''
      return title.includes(q) || eqName.includes(q) || desc.includes(q)
    })
  }, [rows, search, equipmentMap])

  return (
    <>
      <PageHead
        title="Công việc bảo trì"
        sub="Phân công và theo dõi tiến độ công việc bảo trì"
      />

      <section className="card">
        <Toolbar
          value={search}
          onChange={setSearch}
          placeholder="Tìm theo tiêu đề hoặc tên thiết bị…"
          filter={(
            <FilterSelect
              label="Lọc trạng thái"
              value={status}
              onChange={setStatus}
              options={STATUS_OPTIONS}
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
          <div className="loading">Đang tải danh sách công việc…</div>
        )}

        {!error && !loading && (
          <>
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Thiết bị</th>
                    <th>Tiêu đề</th>
                    <th>Kỹ thuật</th>
                    <th>Bắt đầu</th>
                    <th>Trạng thái</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.length ? filtered.map((item) => {
                    const eq = equipmentMap.get(item.equipmentId)
                    return (
                      <tr key={item.id}>
                        <td>
                          {eq ? eq.name : `TB-${item.equipmentId}`}
                          <div className="cell-sub"><span className="code">TB-{item.equipmentId}</span></div>
                        </td>
                        <td className="cell-main">
                          {item.title}
                          {item.description && <div className="cell-sub">{item.description}</div>}
                        </td>
                        <td>{item.technicianId ? `KTV #${item.technicianId}` : 'Chưa phân công'}</td>
                        <td>{date(item.startDate)}</td>
                        <td><StatusBadge value={item.status} /></td>
                      </tr>
                    )
                  }) : (
                    <tr>
                      <td colSpan={5}>
                        <Empty
                          title="Chưa có công việc bảo trì"
                          hint="Thử thay đổi từ khóa tìm kiếm hoặc bộ lọc trạng thái."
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
