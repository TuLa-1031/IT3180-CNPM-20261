import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../../../App'
import { Icon } from '../../../components/Icons'
import { Modal } from '../../../components/Modal'
import { Empty, Field, FilterSelect, FormGrid, PageHead, SelectField, StatusBadge, TableFoot, TextArea, Toolbar } from '../../../components/ui'
import { date } from '../../../lib/format'
import { equipmentApi } from '../api'

const STATUS_OPTIONS = [
  ['', 'Tất cả trạng thái'],
  ['ACTIVE', 'Đang hoạt động'],
  ['MAINTENANCE', 'Đang bảo trì'],
  ['BROKEN', 'Hỏng']
]

const FORM_STATUS_OPTIONS = STATUS_OPTIONS.slice(1)

export default function EquipmentList() {
  const { user, notify } = useApp()
  const canManage = user?.role === 'ADMIN' || user?.role === 'MANAGER'

  const [rows, setRows] = useState([])
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [modalItem, setModalItem] = useState(null) // null = closed, {} = create, item = edit
  const [saving, setSaving] = useState(false)

  const loadEquipment = useCallback(async (signal) => {
    setLoading(true)
    setError(null)
    try {
      const [items, allItems] = await Promise.all([
        equipmentApi.list({ status, q: search.trim() }),
        equipmentApi.list({})
      ])
      if (!signal?.aborted) {
        setRows(items)
        setTotal(allItems.length)
      }
    } catch (err) {
      if (!signal?.aborted) {
        setRows([])
        setTotal(0)
        setError(err.message || 'Không tải được danh sách thiết bị')
      }
    } finally {
      if (!signal?.aborted) setLoading(false)
    }
  }, [status, search])

  useEffect(() => {
    const controller = { aborted: false }
    loadEquipment(controller)
    return () => { controller.aborted = true }
  }, [loadEquipment])

  const handleSave = async (form) => {
    if (saving) return
    const name = String(form.name || '').trim()
    if (!name) {
      notify('Nhập tên thiết bị', 'err')
      return
    }
    const payload = {
      name,
      location: String(form.location || '').trim() || null,
      status: form.status || 'ACTIVE',
      installedAt: form.installedAt || null,
      note: String(form.note || '').trim() || null
    }
    setSaving(true)
    try {
      if (modalItem?.id) {
        await equipmentApi.update(modalItem.id, payload)
        notify('Đã cập nhật thiết bị')
      } else {
        await equipmentApi.create(payload)
        notify('Đã thêm thiết bị mới')
      }
      setModalItem(null)
      await loadEquipment()
    } catch (err) {
      notify(err.message || 'Không lưu được thiết bị', 'err')
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (item) => {
    if (!window.confirm(`Xóa thiết bị "${item.name}"?`)) return
    try {
      await equipmentApi.remove(item.id)
      notify('Đã xóa thiết bị', 'info')
      await loadEquipment()
    } catch (err) {
      notify(err.message || 'Không thể xóa thiết bị', 'err')
    }
  }

  return (
    <>
      <PageHead
        title="Thiết bị"
        sub="Danh mục thiết bị cần bảo trì trong chung cư"
      >
        {canManage && (
          <button className="btn btn-primary" onClick={() => setModalItem({})}>
            <Icon name="plus" size={16} />Thêm thiết bị
          </button>
        )}
      </PageHead>

      <section className="card">
        <Toolbar
          value={search}
          onChange={setSearch}
          placeholder="Tìm theo tên hoặc vị trí thiết bị…"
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
            <button className="btn btn-primary" onClick={() => loadEquipment()}>Thử lại</button>
          </div>
        )}

        {!error && loading && (
          <div className="loading">Đang tải danh sách thiết bị…</div>
        )}

        {!error && !loading && (
          <>
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Mã</th>
                    <th>Tên</th>
                    <th>Vị trí</th>
                    <th>Trạng thái</th>
                    <th>Ngày lắp</th>
                    {canManage && <th className="num">Thao tác</th>}
                  </tr>
                </thead>
                <tbody>
                  {rows.length ? rows.map((item) => (
                    <tr key={item.id}>
                      <td><span className="code">TB-{item.id}</span></td>
                      <td className="cell-main">
                        {item.name}
                        {item.note && <div className="cell-sub">{item.note}</div>}
                      </td>
                      <td>{item.location || '—'}</td>
                      <td><StatusBadge value={item.status} /></td>
                      <td>{date(item.installedAt)}</td>
                      {canManage && (
                        <td>
                          <div className="row-actions">
                            <button className="mini-btn" onClick={() => setModalItem(item)}>Sửa</button>
                            <button className="mini-btn" onClick={() => handleDelete(item)}>Xóa</button>
                          </div>
                        </td>
                      )}
                    </tr>
                  )) : (
                    <tr>
                      <td colSpan={canManage ? 6 : 5}>
                        <Empty
                          title="Chưa có thiết bị"
                          hint="Thử thay đổi từ khóa tìm kiếm hoặc bộ lọc trạng thái."
                        />
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <TableFoot shown={rows.length} total={total} />
          </>
        )}
      </section>

      {modalItem && (
        <Modal
          key={modalItem.id || 'new'}
          title={modalItem.id ? `Cập nhật thiết bị TB-${modalItem.id}` : 'Thêm thiết bị mới'}
          confirmText={saving ? 'Đang lưu…' : (modalItem.id ? 'Lưu thay đổi' : 'Thêm thiết bị')}
          onClose={() => { if (!saving) setModalItem(null) }}
          onConfirm={(data) => { handleSave(data); return false }}
        >
          <FormGrid>
            <Field label="Tên thiết bị *" name="name" value={modalItem.name || ''} required full placeholder="VD: Thang máy A1" />
            <Field label="Vị trí" name="location" value={modalItem.location || ''} placeholder="VD: Tòa A - Sảnh chính" />
            <SelectField label="Trạng thái *" name="status" value={modalItem.status || 'ACTIVE'} options={FORM_STATUS_OPTIONS} />
            <Field label="Ngày lắp đặt" name="installedAt" type="date" value={modalItem.installedAt || ''} />
            <TextArea label="Ghi chú" name="note" value={modalItem.note || ''} />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
