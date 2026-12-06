import { useEffect, useState } from 'react'
import { useApp } from '../App'
import { Modal } from '../components/Modal'
import { Badge, Empty, Field, FilterSelect, FormGrid, Icon, PageHead, SelectField, TableFoot, TextArea, Toolbar } from '../components/ui'
import { householdsApi, residentsApi, residenceChangesApi } from '../features/households/api'
import { RESIDENCE_CHANGE_TYPE_OPTIONS } from '../features/households/constants'
import { CHANGE_TYPE, date } from '../lib/format'

export default function Changes() {
  const { notify } = useApp()
  const [search, setSearch] = useState('')
  const [type, setType] = useState('')
  const [rows, setRows] = useState([])
  const [residents, setResidents] = useState([])
  const [households, setHouseholds] = useState([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const [modal, setModal] = useState(null)
  const [page, setPage] = useState(1)
  const pageSize = 20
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

  const current = modal?.id ? rows.find((change) => change.id === modal.id) : null
  const close = () => setModal(null)

  const save = async (form) => {
    const selectedResident = residents.find((item) => item.id === Number(form.residentId))
    if (!selectedResident) {
      notify('Chọn cư dân cần ghi nhận', 'err')
      return false
    }
    const body = {
      residentId: selectedResident.id,
      householdId: selectedResident.householdId,
      changeType: form.changeType,
      startDate: form.startDate,
      endDate: form.endDate || null,
      destinationOrOrigin: String(form.destinationOrOrigin || '').trim(),
      reason: String(form.reason || '').trim()
    }
    try {
      if (current) await residenceChangesApi.update(current.id, body)
      else await residenceChangesApi.create(body)
      notify(current ? 'Đã cập nhật biến động' : 'Đã ghi nhận biến động')
      setRetry((value) => value + 1)
      return true
    } catch (requestError) {
      notify(requestError.message || 'Không lưu được biến động', 'err')
      return false
    }
  }

  const remove = async (change) => {
    if (!window.confirm('Xóa biến động nhân khẩu này?')) return
    try {
      await residenceChangesApi.delete(change.id)
      notify('Đã xóa biến động')
      setRetry((value) => value + 1)
    } catch (requestError) {
      notify(requestError.message || 'Không thể xóa biến động', 'err')
    }
  }

  const residentOptions = residents.map((item) => [
    item.id,
    `${item.fullName}, ${household(item.householdId)?.apartmentNumber || ''}`
  ])

  const pageCount = Math.max(1, Math.ceil(rows.length / pageSize))
  const visiblePageRows = rows.slice((page - 1) * pageSize, page * pageSize)

  useEffect(() => {
    setPage(1)
  }, [type, search])

  useEffect(() => {
    setPage((value) => Math.min(value, pageCount))
  }, [pageCount])

  return (
    <>
      <PageHead title="Biến đổi nhân khẩu" sub="Theo dõi tạm trú, tạm vắng và biến động cư dân">
        <button className="btn btn-primary" onClick={() => setModal({ type: 'edit' })}><Icon name="plus" size={16} />Ghi nhận biến động</button>
      </PageHead>
      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm cư dân, mã hộ, CCCD, địa chỉ…"
          filter={<FilterSelect label="Lọc loại biến đổi" value={type} onChange={setType}
            options={RESIDENCE_CHANGE_TYPE_OPTIONS} />} />
        <div className="table-wrap">
          <table className="data">
            <thead><tr><th>Cư dân</th><th>Căn hộ</th><th>Loại biến đổi</th><th>Từ ngày</th><th>Đến ngày</th><th>Địa chỉ liên quan</th><th>Lý do</th><th className="num">Thao tác</th></tr></thead>
            <tbody>
              {loading ? <tr><td colSpan={8} role="status">Đang tải dữ liệu biến động…</td></tr>
                : error ? <tr><td colSpan={8} role="alert">{error} <button className="mini-btn" onClick={() => setRetry((value) => value + 1)}>Thử lại</button></td></tr>
                  : visiblePageRows.length ? visiblePageRows.map((c) => {
                const meta = CHANGE_TYPE[c.changeType] || [c.changeType, 'gray']
                return (
                  <tr key={c.id}>
                    <td className="cell-main">{resident(c.residentId)?.fullName || '—'}</td>
                    <td>{household(c.householdId)?.apartmentNumber || '—'}</td>
                    <td><Badge text={meta[0]} tone={meta[1]} /></td>
                    <td>{date(c.startDate)}</td><td>{date(c.endDate)}</td>
                    <td>{c.destinationOrOrigin || '—'}</td>
                    <td className="muted">{c.reason || '—'}</td>
                    <td><div className="row-actions">
                      <button className="mini-btn" onClick={() => setModal({ type: 'edit', id: c.id })}>Sửa</button>
                      <button className="mini-btn" onClick={() => remove(c)}>Xóa</button>
                    </div></td>
                  </tr>
                )
              }) : <tr><td colSpan={8}><Empty title="Chưa có biến động nào" hint="Thử thay đổi từ khóa hoặc bộ lọc." /></td></tr>}
            </tbody>
          </table>
        </div>
        <TableFoot shown={visiblePageRows.length} total={total} />
        {pageCount > 1 && (
          <div className="table-foot">
            <button className="mini-btn" type="button" disabled={page <= 1} onClick={() => setPage((value) => value - 1)}>Trang trước</button>
            <span>Trang {page} / {pageCount}</span>
            <button className="mini-btn" type="button" disabled={page >= pageCount} onClick={() => setPage((value) => value + 1)}>Trang sau</button>
          </div>
        )}
      </section>
      {modal?.type === 'edit' && (
        <Modal title={current ? 'Sửa biến động nhân khẩu' : 'Ghi nhận biến động nhân khẩu'} wide onClose={close} onConfirm={save}>
          <FormGrid>
            <SelectField label="Cư dân" name="residentId" value={current?.residentId} options={residentOptions} />
            <SelectField label="Loại biến động" name="changeType" value={current?.changeType}
              options={RESIDENCE_CHANGE_TYPE_OPTIONS.filter(([value]) => value)} />
            <Field label="Từ ngày" name="startDate" type="date" value={current?.startDate} required />
            <Field label="Đến ngày" name="endDate" type="date" value={current?.endDate} />
            <Field label="Địa chỉ liên quan" name="destinationOrOrigin" value={current?.destinationOrOrigin} />
            <TextArea label="Lý do" name="reason" value={current?.reason} />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
