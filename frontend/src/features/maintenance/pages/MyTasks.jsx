import { useCallback, useEffect, useMemo, useState } from 'react'
import { useApp } from '../../../App'
import { Modal } from '../../../components/Modal'
import { Badge, Empty, FilterSelect, FormGrid, PageHead, StatusBadge, TableFoot, TextArea, Toolbar } from '../../../components/ui'
import { date } from '../../../lib/format'
import { equipmentApi, taskApi } from '../api'

const STATUS_OPTIONS = [
  ['', 'Tất cả trạng thái'],
  ['PENDING', 'Chờ xử lý'],
  ['IN_PROGRESS', 'Đang xử lý'],
  ['DONE', 'Hoàn thành']
]

const PRIORITY_META = {
  LOW: ['Thấp', 'gray'],
  MEDIUM: ['Trung bình', 'blue'],
  HIGH: ['Cao', 'gold'],
  URGENT: ['Khẩn cấp', 'red']
}

export default function MyTasks() {
  const { notify } = useApp()

  const [rows, setRows] = useState([])
  const [equipments, setEquipments] = useState([])
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [completeModal, setCompleteModal] = useState(null)
  const [saving, setSaving] = useState(false)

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
        setError(err.message || 'Không tải được danh sách công việc của bạn')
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

  const handleStart = async (item) => {
    if (saving) return
    setSaving(true)
    try {
      await taskApi.action('status', item.id, { status: 'IN_PROGRESS' })
      notify('Đã bắt đầu thực hiện công việc')
      await loadData()
    } catch (err) {
      notify(err.message || 'Không cập nhật được trạng thái', 'err')
    } finally {
      setSaving(false)
    }
  }

  const handleComplete = async (form) => {
    if (saving || !completeModal) return
    setSaving(true)
    try {
      await taskApi.action('status', completeModal.id, {
        status: 'DONE',
        result: String(form.result || '').trim() || null
      })
      notify('Đã hoàn thành công việc')
      setCompleteModal(null)
      await loadData()
    } catch (err) {
      notify(err.message || 'Không hoàn thành được công việc', 'err')
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <PageHead
        title="Việc của tôi"
        sub="Danh sách công việc bảo trì được giao cho bạn"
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
          <div className="loading">Đang tải công việc của bạn…</div>
        )}

        {!error && !loading && (
          <>
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Tiêu đề</th>
                    <th>Thiết bị</th>
                    <th>Ưu tiên</th>
                    <th>Bắt đầu</th>
                    <th>Trạng thái</th>
                    <th className="num">Thao tác</th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.length ? filtered.map((item) => {
                    const eq = equipmentMap.get(item.equipmentId)
                    const [prioLabel, prioTone] = PRIORITY_META[item.priority] || [item.priority || '—', 'gray']
                    return (
                      <tr key={item.id}>
                        <td className="cell-main">
                          {item.title}
                          {item.description && <div className="cell-sub">{item.description}</div>}
                        </td>
                        <td>
                          {eq ? eq.name : `TB-${item.equipmentId}`}
                          <div className="cell-sub"><span className="code">TB-{item.equipmentId}</span></div>
                        </td>
                        <td><Badge text={prioLabel} tone={prioTone} /></td>
                        <td>{date(item.startDate)}</td>
                        <td><StatusBadge value={item.status} /></td>
                        <td>
                          <div className="row-actions">
                            {item.status === 'PENDING' && (
                              <button className="mini-btn" disabled={saving} onClick={() => handleStart(item)}>
                                Bắt đầu
                              </button>
                            )}
                            {item.status === 'IN_PROGRESS' && (
                              <button className="mini-btn" disabled={saving} onClick={() => setCompleteModal(item)}>
                                Hoàn thành
                              </button>
                            )}
                            {(item.status === 'DONE' || item.status === 'CANCELLED') && (
                              <span className="cell-sub">{item.result || '—'}</span>
                            )}
                          </div>
                        </td>
                      </tr>
                    )
                  }) : (
                    <tr>
                      <td colSpan={6}>
                        <Empty
                          title="Chưa có công việc được giao"
                          hint="Khi quản lý phân công việc cho bạn, danh sách sẽ hiển thị tại đây."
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

      {completeModal && (
        <Modal
          key={`done-${completeModal.id}`}
          title={`Hoàn thành: ${completeModal.title}`}
          confirmText={saving ? 'Đang lưu…' : 'Xác nhận hoàn thành'}
          onClose={() => { if (!saving) setCompleteModal(null) }}
          onConfirm={(data) => { handleComplete(data); return false }}
        >
          <FormGrid>
            <TextArea
              label="Kết quả xử lý"
              name="result"
              value={completeModal.result || ''}
            />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
