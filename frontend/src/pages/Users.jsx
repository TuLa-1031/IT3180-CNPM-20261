import { useEffect, useMemo, useState } from 'react'
import { useApp } from '../App'
import { Modal } from '../components/Modal'
import { Empty, Field, FilterSelect, FormGrid, Icon, PageHead, SelectField, StatusBadge, TableFoot, Toolbar } from '../components/ui'
import { residentsApi } from '../features/households/api'
import { usersApi } from '../features/users/api'
import { date, statusMeta } from '../lib/format'

const ROLE_OPTIONS = ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'TECHNICIAN', 'RESIDENT']
  .map((role) => [role, statusMeta(role)[0]])

const ACCOUNT_STATUS_OPTIONS = [
  ['ACTIVE', 'Đang hoạt động'],
  ['LOCKED', 'Đã khóa']
]

export default function Users() {
  const { notify, user: currentUser } = useApp()
  const [rows, setRows] = useState([])
  const [residents, setResidents] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const [search, setSearch] = useState('')
  const [role, setRole] = useState('')
  const [status, setStatus] = useState('')
  const [modal, setModal] = useState(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([usersApi.list(), residentsApi.list({})])
      .then(([userRows, residentRows]) => {
        if (active) { setRows(userRows); setResidents(residentRows) }
      })
      .catch((requestError) => {
        if (active) {
          setRows([])
          setResidents([])
          setError(requestError.message || 'Không tải được danh sách tài khoản')
        }
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [retry])

  const resident = (id) => residents.find((item) => item.id === id)
  const linkedResidentIds = new Set(rows.filter((item) => item.residentId != null).map((item) => item.residentId))

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    return rows.filter((item) => {
      if (role && item.role !== role) return false
      if (status && item.status !== status) return false
      if (!q) return true
      return [item.username, item.fullName, item.email, item.phone]
        .some((value) => String(value || '').toLowerCase().includes(q))
    })
  }, [rows, search, role, status])

  const availableResidents = modal?.item?.id
    ? residents.filter((item) => !linkedResidentIds.has(item.id) || item.id === modal.item.residentId)
    : residents.filter((item) => !linkedResidentIds.has(item.id))
  const residentOptions = [['', '— Không liên kết —'], ...availableResidents.map((item) => [
    String(item.id), `${item.fullName} · nhân khẩu #${item.id}`
  ])]

  const close = () => { if (!saving) setModal(null) }

  const save = async (form) => {
    if (saving) return
    setSaving(true)
    try {
      const password = String(form.password || '')
      const body = {
        fullName: String(form.fullName || '').trim(),
        email: String(form.email || '').trim(),
        phone: String(form.phone || '').trim(),
        role: form.role,
        status: form.status,
        residentId: form.residentId ? Number(form.residentId) : null
      }
      if (modal.item?.id) {
        if (password.trim()) body.password = password
        await usersApi.update(modal.item.id, body)
        notify('Đã cập nhật tài khoản')
      } else {
        await usersApi.create({
          ...body,
          username: String(form.username || '').trim(),
          password
        })
        notify('Đã thêm tài khoản')
      }
      setModal(null)
      setRetry((value) => value + 1)
    } catch (requestError) {
      notify(requestError.message || 'Không lưu được tài khoản', 'err')
    } finally {
      setSaving(false)
    }
  }

  const toggleStatus = async (item) => {
    const nextStatus = item.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE'
    if (nextStatus === 'LOCKED' && !window.confirm(`Khóa tài khoản "${item.username}"?`)) return
    try {
      await usersApi.setStatus(item.id, nextStatus)
      notify(nextStatus === 'LOCKED' ? 'Đã khóa tài khoản' : 'Đã mở khóa tài khoản')
      setRetry((value) => value + 1)
    } catch (requestError) {
      notify(requestError.message || 'Không cập nhật được trạng thái tài khoản', 'err')
    }
  }

  const editing = modal?.item

  return (
    <>
      <PageHead title="Người dùng" sub="Quản lý tài khoản nhân viên và cư dân">
        <button className="btn btn-primary" onClick={() => setModal({ type: 'create' })}>
          <Icon name="plus" size={16} />Thêm tài khoản
        </button>
      </PageHead>
      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm tên đăng nhập, họ tên, email, điện thoại…"
          filter={(
            <>
              <FilterSelect label="Lọc vai trò" value={role} onChange={setRole}
                options={[['', 'Mọi vai trò'], ...ROLE_OPTIONS]} />
              <FilterSelect label="Lọc trạng thái" value={status} onChange={setStatus}
                options={[['', 'Mọi trạng thái'], ...ACCOUNT_STATUS_OPTIONS]} />
            </>
          )} />
        <div className="table-wrap">
          <table className="data">
            <thead><tr>
              <th>Tài khoản</th><th>Họ và tên</th><th>Vai trò</th><th>Nhân khẩu liên kết</th>
              <th>Trạng thái</th><th>Ngày tạo</th><th className="num">Thao tác</th>
            </tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={7} role="status">Đang tải danh sách tài khoản…</td></tr>
                : error ? <tr><td colSpan={7} role="alert">{error} <button className="mini-btn" onClick={() => setRetry((value) => value + 1)}>Thử lại</button></td></tr>
                  : filtered.length ? filtered.map((item) => (
                    <tr key={item.id}>
                      <td className="cell-main">{item.username}
                        <div className="cell-sub">{item.email || '—'} · {item.phone || '—'}</div></td>
                      <td>{item.fullName}</td>
                      <td>{statusMeta(item.role)[0]}</td>
                      <td>{item.residentId ? (resident(item.residentId)?.fullName || `Nhân khẩu #${item.residentId}`) : '—'}</td>
                      <td><StatusBadge value={item.status} /></td>
                      <td>{date(item.createdAt)}</td>
                      <td><div className="row-actions">
                        <button className="mini-btn" onClick={() => setModal({ type: 'edit', item })}>Sửa</button>
                        {item.id !== currentUser?.id && (
                          <button className="mini-btn" onClick={() => toggleStatus(item)}>
                            {item.status === 'ACTIVE' ? 'Khóa' : 'Mở khóa'}
                          </button>
                        )}
                      </div></td>
                    </tr>
                  )) : <tr><td colSpan={7}><Empty title="Không tìm thấy tài khoản" hint="Thử thay đổi từ khóa hoặc bộ lọc." /></td></tr>}
            </tbody>
          </table>
        </div>
        <TableFoot shown={filtered.length} total={rows.length} />
      </section>

      {modal && (
        <Modal
          key={editing?.id || 'new'}
          title={editing ? `Sửa tài khoản ${editing.username}` : 'Thêm tài khoản'}
          confirmText={saving ? 'Đang lưu…' : (editing ? 'Lưu thay đổi' : 'Tạo tài khoản')}
          wide
          onClose={close}
          onConfirm={(data) => { save(data); return false }}
        >
          <FormGrid>
            <Field label="Tên đăng nhập *" name="username" value={editing?.username || ''}
              required disabled={Boolean(editing)} full />
            <Field label={editing ? 'Mật khẩu mới' : 'Mật khẩu *'} name="password" type="password"
              required={!editing} min={6} placeholder={editing ? 'Để trống nếu không đổi' : ''} />
            <Field label="Họ và tên *" name="fullName" value={editing?.fullName || ''} required />
            <Field label="Email" name="email" type="email" value={editing?.email || ''} />
            <Field label="Điện thoại" name="phone" value={editing?.phone || ''} />
            <SelectField label="Vai trò" name="role" value={editing?.role || 'RESIDENT'} options={ROLE_OPTIONS} />
            <SelectField label="Trạng thái" name="status" value={editing?.status || 'ACTIVE'} options={ACCOUNT_STATUS_OPTIONS} />
            <SelectField label="Nhân khẩu liên kết (chỉ tài khoản cư dân)" name="residentId" full
              value={editing?.residentId ? String(editing.residentId) : ''} options={residentOptions} />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
