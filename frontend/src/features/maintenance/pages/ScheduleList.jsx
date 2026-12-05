import { useCallback, useEffect, useMemo, useState } from 'react'
import { useApp } from '../../../App'
import { Icon } from '../../../components/Icons'
import { Modal } from '../../../components/Modal'
import { Empty, Field, FilterSelect, FormGrid, PageHead, SelectField, StatusBadge, TableFoot, TextArea, Toolbar } from '../../../components/ui'
import { date } from '../../../lib/format'
import { equipmentApi, scheduleApi } from '../api'

const FREQUENCY_LABELS = {
  MONTHLY: 'Hàng tháng',
  QUARTERLY: 'Hàng quý',
  HALF_YEARLY: '6 tháng',
  YEARLY: 'Hàng năm'
}

const FREQUENCY_OPTIONS = Object.entries(FREQUENCY_LABELS)

const SCHEDULE_STATUS_OPTIONS = [
  ['PLANNED', 'Đã lên lịch'],
  ['DONE', 'Hoàn thành'],
  ['CANCELLED', 'Đã hủy']
]

export default function ScheduleList() {
  const { user, notify } = useApp()
  const canManage = user?.role === 'ADMIN' || user?.role === 'MANAGER'

  const [rows, setRows] = useState([])
  const [equipments, setEquipments] = useState([])
  const [equipmentId, setEquipmentId] = useState('')
  const [search, setSearch] = useState('')
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [modalItem, setModalItem] = useState(null)
  const [saving, setSaving] = useState(false)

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

  const formEquipmentOptions = useMemo(
    () => equipments.map((eq) => [String(eq.id), `TB-${eq.id} · ${eq.name}`]),
    [equipments]
  )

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

  const handleSave = async (form) => {
    if (saving) return
    const eqId = Number(form.equipmentId)
    if (!eqId || !form.plannedDate) {
      notify('Chọn thiết bị và ngày bảo trì', 'err')
      return
    }
    const payload = {
      equipmentId: eqId,
      plannedDate: form.plannedDate,
      frequency: form.frequency || 'MONTHLY',
      status: form.status || 'PLANNED',
      note: String(form.note || '').trim() || null
    }
    setSaving(true)
    try {
      if (modalItem?.id) {
        await scheduleApi.update(modalItem.id, payload)
        notify('Đã cập nhật lịch bảo trì')
      } else {
        await scheduleApi.create(payload)
        notify('Đã tạo lịch bảo trì')
      }
      setModalItem(null)
      await loadData()
    } catch (err) {
      notify(err.message || 'Không lưu được lịch bảo trì', 'err')
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (item) => {
    if (!window.confirm('Xóa lịch bảo trì này?')) return
    try {
      await scheduleApi.remove(item.id)
      notify('Đã xóa lịch bảo trì', 'info')
      await loadData()
    } catch (err) {
      notify(err.message || 'Không thể xóa lịch bảo trì', 'err')
    }
  }

  return (
    <>
      <PageHead
        title="Lịch bảo trì"
        sub="Lịch bảo trì định kỳ theo thiết bị trong chung cư"
      >
        {canManage && (
          <button
            className="btn btn-primary"
            disabled={!equipments.length}
            onClick={() => setModalItem({ equipmentId: equipments[0]?.id })}
          >
            <Icon name="plus" size={16} />Thêm lịch bảo trì
          </button>
        )}
      </PageHead>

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
                    {canManage && <th className="num">Thao tác</th>}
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
                        {canManage && (
                          <td>
                            <div className="row-actions">
                              <button className="mini-btn" onClick={() => setModalItem(item)}>Sửa</button>
                              <button className="mini-btn" onClick={() => handleDelete(item)}>Xóa</button>
                            </div>
                          </td>
                        )}
                      </tr>
                    )
                  }) : (
                    <tr>
                      <td colSpan={canManage ? 5 : 4}>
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

      {modalItem && (
        <Modal
          key={modalItem.id || 'new'}
          title={modalItem.id ? 'Cập nhật lịch bảo trì' : 'Thêm lịch bảo trì'}
          confirmText={saving ? 'Đang lưu…' : (modalItem.id ? 'Lưu thay đổi' : 'Tạo lịch')}
          onClose={() => { if (!saving) setModalItem(null) }}
          onConfirm={(data) => { handleSave(data); return false }}
        >
          <FormGrid>
            <SelectField
              label="Thiết bị *"
              name="equipmentId"
              value={String(modalItem.equipmentId || equipments[0]?.id || '')}
              options={formEquipmentOptions}
              full
            />
            <Field label="Ngày dự kiến *" name="plannedDate" type="date" value={modalItem.plannedDate || ''} required />
            <SelectField
              label="Tần suất *"
              name="frequency"
              value={modalItem.frequency || 'MONTHLY'}
              options={FREQUENCY_OPTIONS}
            />
            {modalItem.id && (
              <SelectField
                label="Trạng thái"
                name="status"
                value={modalItem.status || 'PLANNED'}
                options={SCHEDULE_STATUS_OPTIONS}
                full
              />
            )}
            <TextArea label="Ghi chú" name="note" value={modalItem.note || ''} />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
