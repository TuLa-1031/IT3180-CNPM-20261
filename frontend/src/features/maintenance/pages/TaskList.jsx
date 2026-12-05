import { useCallback, useEffect, useMemo, useState } from 'react'
import { useApp } from '../../../App'
import { Icon } from '../../../components/Icons'
import { Modal } from '../../../components/Modal'
import { Empty, Field, FilterSelect, FormGrid, PageHead, SelectField, StatusBadge, TableFoot, TextArea, Toolbar } from '../../../components/ui'
import { date } from '../../../lib/format'
import { equipmentApi, taskApi, technicianApi } from '../api'

const STATUS_OPTIONS = [
  ['', 'Tất cả trạng thái'],
  ['PENDING', 'Chờ xử lý'],
  ['IN_PROGRESS', 'Đang xử lý'],
  ['DONE', 'Hoàn thành'],
  ['CANCELLED', 'Đã hủy']
]

const FORM_STATUS_OPTIONS = STATUS_OPTIONS.slice(1)

// Kỹ thuật chỉ cập nhật tiến độ; hủy việc là quyền của quản lý (spec §2.2).
const statusOptionsFor = (role) => (role === 'TECHNICIAN'
  ? FORM_STATUS_OPTIONS.filter(([value]) => value !== 'CANCELLED')
  : FORM_STATUS_OPTIONS)

const PRIORITY_OPTIONS = [
  ['LOW', 'Thấp'],
  ['MEDIUM', 'Trung bình'],
  ['HIGH', 'Cao'],
  ['URGENT', 'Khẩn cấp']
]

export default function TaskList() {
  const { user, notify } = useApp()
  const canManage = user?.role === 'ADMIN' || user?.role === 'MANAGER'

  const [rows, setRows] = useState([])
  const [equipments, setEquipments] = useState([])
  const [technicians, setTechnicians] = useState([])
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [taskModal, setTaskModal] = useState(null)
  const [assignModal, setAssignModal] = useState(null)
  const [statusModal, setStatusModal] = useState(null)
  const [saving, setSaving] = useState(false)

  const loadData = useCallback(async (signal) => {
    setLoading(true)
    setError(null)
    try {
      const [taskItems, allTasks, equipmentItems, techItems] = await Promise.all([
        taskApi.list({ status }),
        taskApi.list({}),
        equipmentApi.list(),
        canManage ? technicianApi.list() : Promise.resolve([])
      ])
      if (!signal?.aborted) {
        setRows(taskItems)
        setTotal(allTasks.length)
        setEquipments(equipmentItems)
        setTechnicians(techItems)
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
  }, [status, canManage])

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

  const formEquipmentOptions = useMemo(
    () => equipments.map((eq) => [String(eq.id), `TB-${eq.id} · ${eq.name}`]),
    [equipments]
  )

  const formTechnicianOptions = useMemo(() => [
    ['', 'Chưa phân công'],
    ...technicians.map((tech) => [
      String(tech.id),
      tech.status === 'INACTIVE' ? `${tech.fullName} (Ngừng hoạt động)` : tech.fullName
    ])
  ], [technicians])

  const assignTechnicianOptions = useMemo(
    () => technicians.map((tech) => [
      String(tech.id),
      tech.status === 'INACTIVE' ? `${tech.fullName} (Ngừng hoạt động)` : tech.fullName
    ]),
    [technicians]
  )

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return rows
    return rows.filter((item) => {
      const eq = equipmentMap.get(item.equipmentId)
      const tech = technicianMap.get(item.technicianId)
      const eqName = eq?.name?.toLowerCase() || ''
      const techName = tech?.fullName?.toLowerCase() || ''
      const title = item.title?.toLowerCase() || ''
      const desc = item.description?.toLowerCase() || ''
      return title.includes(q) || eqName.includes(q) || desc.includes(q) || techName.includes(q)
    })
  }, [rows, search, equipmentMap, technicianMap])

  const handleSaveTask = async (form) => {
    if (saving) return
    const equipmentId = Number(form.equipmentId)
    const title = String(form.title || '').trim()
    if (!equipmentId || !title) {
      notify('Chọn thiết bị và nhập tiêu đề công việc', 'err')
      return
    }
    const payload = {
      equipmentId,
      scheduleId: taskModal?.scheduleId || null,
      technicianId: form.technicianId ? Number(form.technicianId) : null,
      title,
      description: String(form.description || '').trim() || null,
      priority: form.priority || 'MEDIUM',
      startDate: taskModal?.startDate || null,
      endDate: taskModal?.endDate || null,
      status: taskModal?.id ? (taskModal.status || 'PENDING') : 'PENDING',
      result: taskModal?.result || null
    }
    setSaving(true)
    try {
      if (taskModal?.id) {
        await taskApi.update(taskModal.id, payload)
        notify('Đã cập nhật công việc')
      } else {
        await taskApi.create(payload)
        notify('Đã tạo công việc bảo trì')
      }
      setTaskModal(null)
      await loadData()
    } catch (err) {
      notify(err.message || 'Không lưu được công việc', 'err')
    } finally {
      setSaving(false)
    }
  }

  const handleAssign = async (form) => {
    if (saving) return
    const technicianId = Number(form.technicianId)
    if (!technicianId) {
      notify('Chọn kỹ thuật viên', 'err')
      return
    }
    setSaving(true)
    try {
      await taskApi.action('assign', assignModal.id, { technicianId })
      notify('Đã giao việc cho kỹ thuật viên')
      setAssignModal(null)
      await loadData()
    } catch (err) {
      notify(err.message || 'Không thể giao việc', 'err')
    } finally {
      setSaving(false)
    }
  }

  const handleUpdateStatus = async (form) => {
    if (saving) return
    setSaving(true)
    try {
      await taskApi.action('status', statusModal.id, {
        status: form.status,
        result: String(form.result || '').trim() || null
      })
      notify('Đã cập nhật trạng thái công việc')
      setStatusModal(null)
      await loadData()
    } catch (err) {
      notify(err.message || 'Không cập nhật được trạng thái', 'err')
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (item) => {
    if (!window.confirm(`Xóa công việc "${item.title}"?`)) return
    try {
      await taskApi.remove(item.id)
      notify('Đã xóa công việc', 'info')
      await loadData()
    } catch (err) {
      notify(err.message || 'Không thể xóa công việc', 'err')
    }
  }

  return (
    <>
      <PageHead
        title="Công việc bảo trì"
        sub="Phân công và theo dõi tiến độ công việc bảo trì"
      >
        {canManage && (
          <button
            className="btn btn-primary"
            disabled={!equipments.length}
            onClick={() => setTaskModal({ equipmentId: equipments[0]?.id, priority: 'MEDIUM' })}
          >
            <Icon name="plus" size={16} />Thêm công việc
          </button>
        )}
      </PageHead>

      <section className="card">
        <Toolbar
          value={search}
          onChange={setSearch}
          placeholder="Tìm theo tiêu đề, kỹ thuật hoặc tên thiết bị…"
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
                    <th className="num">Thao tác</th>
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
                          {item.description && <div className="cell-sub">{item.description}</div>}
                        </td>
                        <td>{tech ? tech.fullName : (item.technicianId ? `KTV #${item.technicianId}` : 'Chưa phân công')}</td>
                        <td>{date(item.startDate)}</td>
                        <td><StatusBadge value={item.status} /></td>
                        <td>
                          <div className="row-actions">
                            {canManage && (
                              <>
                                <button className="mini-btn" onClick={() => setTaskModal(item)}>Sửa</button>
                                <button className="mini-btn" onClick={() => setAssignModal(item)}>Giao việc</button>
                              </>
                            )}
                            <button className="mini-btn" onClick={() => setStatusModal(item)}>Trạng thái</button>
                            {canManage && (
                              <button className="mini-btn" onClick={() => handleDelete(item)}>Xóa</button>
                            )}
                          </div>
                        </td>
                      </tr>
                    )
                  }) : (
                    <tr>
                      <td colSpan={6}>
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

      {taskModal && (
        <Modal
          key={taskModal.id || 'new'}
          title={taskModal.id ? 'Cập nhật công việc bảo trì' : 'Thêm công việc bảo trì'}
          confirmText={saving ? 'Đang lưu…' : (taskModal.id ? 'Lưu thay đổi' : 'Tạo công việc')}
          onClose={() => { if (!saving) setTaskModal(null) }}
          onConfirm={(data) => { handleSaveTask(data); return false }}
        >
          <FormGrid>
            <SelectField
              label="Thiết bị *"
              name="equipmentId"
              value={String(taskModal.equipmentId || equipments[0]?.id || '')}
              options={formEquipmentOptions}
              full
            />
            <Field label="Tiêu đề *" name="title" value={taskModal.title || ''} required full placeholder="VD: Bảo trì thang máy định kỳ" />
            <SelectField
              label="Mức độ ưu tiên"
              name="priority"
              value={taskModal.priority || 'MEDIUM'}
              options={PRIORITY_OPTIONS}
            />
            <SelectField
              label="Kỹ thuật viên"
              name="technicianId"
              value={taskModal.technicianId ? String(taskModal.technicianId) : ''}
              options={formTechnicianOptions}
            />
            <TextArea label="Mô tả công việc" name="description" value={taskModal.description || ''} />
          </FormGrid>
        </Modal>
      )}

      {assignModal && (
        <Modal
          key={`assign-${assignModal.id}`}
          title={`Giao việc: ${assignModal.title}`}
          confirmText={saving ? 'Đang lưu…' : 'Giao việc'}
          onClose={() => { if (!saving) setAssignModal(null) }}
          onConfirm={(data) => { handleAssign(data); return false }}
        >
          <FormGrid>
            <SelectField
              label="Chọn kỹ thuật viên *"
              name="technicianId"
              value={assignModal.technicianId ? String(assignModal.technicianId) : (technicians[0] ? String(technicians[0].id) : '')}
              options={assignTechnicianOptions}
              full
            />
          </FormGrid>
        </Modal>
      )}

      {statusModal && (
        <Modal
          key={`status-${statusModal.id}`}
          title={`Cập nhật trạng thái: ${statusModal.title}`}
          confirmText={saving ? 'Đang lưu…' : 'Cập nhật'}
          onClose={() => { if (!saving) setStatusModal(null) }}
          onConfirm={(data) => { handleUpdateStatus(data); return false }}
        >
          <FormGrid>
            <SelectField
              label="Trạng thái *"
              name="status"
              value={statusModal.status || 'PENDING'}
              options={statusOptionsFor(user?.role)}
              full
            />
            <TextArea label="Kết quả / Ghi chú xử lý" name="result" value={statusModal.result || ''} />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
