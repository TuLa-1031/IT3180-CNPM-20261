import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../../../App'
import { Icon } from '../../../components/Icons'
import { Modal } from '../../../components/Modal'
import { Badge, Empty, Field, FilterSelect, FormGrid, PageHead, SelectField, StatusBadge, TableFoot, TextArea, Toolbar } from '../../../components/ui'
import { date, enumLabel, statusMeta } from '../../../lib/format'
import { feedbacksApi } from '../api'
import { CATEGORY, FEEDBACK_STATUS, PRIORITY, categoryOptions, priorityOptions } from '../constants'
import FeedbackDetail from './FeedbackDetail'
import FeedbackStats from './FeedbackStats'

const STATUS_FILTER = [['', 'Mọi trạng thái'], ...FEEDBACK_STATUS.map((s) => [s, statusMeta(s)[0]])]
const CATEGORY_FILTER = [['', 'Mọi loại'], ...Object.entries(CATEGORY).map(([value, [label]]) => [value, label])]

export default function FeedbackList() {
  const { notify } = useApp()
  const [rows, setRows] = useState([])
  const [state, setState] = useState('loading') // loading | ready | error
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [category, setCategory] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [open, setOpen] = useState(false)
  const [households, setHouseholds] = useState([])
  const [selectedId, setSelectedId] = useState(null)
  const [showStats, setShowStats] = useState(false)
  const [picked, setPicked] = useState([])
  const [merging, setMerging] = useState(false)

  const load = useCallback(() => {
    setState('loading')
    feedbacksApi.list({ status, category, from, to, size: 100 })
      .then((data) => { setRows(data); setState('ready') })
      .catch((err) => { setError(err.message); setState('error') })
  }, [status, category, from, to])

  useEffect(() => { load() }, [load])

  const openForm = () => {
    setOpen(true)
    feedbacksApi.households().then(setHouseholds).catch((err) => notify(err.message, 'err'))
  }

  const create = (form) => {
    if (!form.householdId) { notify('Chọn hộ gửi phản ánh', 'err'); return false }
    if (!String(form.content || '').trim()) { notify('Nhập nội dung phản ánh', 'err'); return false }
    feedbacksApi.create({
      householdId: Number(form.householdId),
      category: form.category,
      priority: form.priority,
      content: form.content.trim()
    }).then(() => { notify('Đã ghi nhận phản ánh'); setOpen(false); load() })
      .catch((err) => notify(err.fieldErrors?.[0]?.message || err.message, 'err'))
    return false
  }

  const toggle = (id) => setPicked((cur) => (cur.includes(id) ? cur.filter((x) => x !== id) : [...cur, id]))

  const merge = (form) => {
    const targetId = Number(form.targetId)
    if (!targetId) { notify('Chọn phản ánh đích', 'err'); return false }
    feedbacksApi.merge({ ids: picked.filter((id) => id !== targetId), targetId })
      .then(() => { notify('Đã gộp phản ánh'); setMerging(false); setPicked([]); load() })
      .catch((err) => notify(err.fieldErrors?.[0]?.message || err.message, 'err'))
    return false
  }

  if (showStats) return <FeedbackStats onBack={() => setShowStats(false)} />

  if (selectedId) {
    return <FeedbackDetail id={selectedId} onBack={() => { setSelectedId(null); load() }} />
  }

  const term = search.trim().toLowerCase()
  const filtered = rows.filter((r) => !term
    || [r.householdCode, r.apartmentNumber, r.residentName, r.content].some((v) => String(v || '').toLowerCase().includes(term)))

  return (
    <>
      <PageHead title="Phản ánh" sub="Tiếp nhận, phân loại và phản hồi yêu cầu của cư dân">
        <button className="btn btn-ghost" onClick={() => setShowStats(true)}>
          <Icon name="stats" size={16} />Thống kê
        </button>
        <button className="btn btn-ghost" disabled={picked.length < 2} onClick={() => setMerging(true)}>
          Gộp phản ánh{picked.length ? ` (${picked.length})` : ''}
        </button>
        <button className="btn btn-primary" onClick={openForm}>
          <Icon name="plus" size={16} />Ghi nhận phản ánh
        </button>
      </PageHead>

      <section className="card">
        <Toolbar value={search} onChange={setSearch} placeholder="Tìm theo hộ, người gửi, nội dung…"
          filter={(
            <>
              <FilterSelect value={status} onChange={setStatus} options={STATUS_FILTER} label="Lọc theo trạng thái" />
              <FilterSelect value={category} onChange={setCategory} options={CATEGORY_FILTER} label="Lọc theo loại" />
              <input type="date" className="filter-select" value={from} onChange={(e) => setFrom(e.target.value)} aria-label="Từ ngày" />
              <input type="date" className="filter-select" value={to} onChange={(e) => setTo(e.target.value)} aria-label="Đến ngày" />
            </>
          )} />
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr><th></th><th>Mã</th><th>Hộ</th><th>Người gửi</th><th>Loại</th><th>Ưu tiên</th><th>Trạng thái</th><th>Ngày</th><th className="num">Thao tác</th></tr>
            </thead>
            <tbody>
              {state === 'loading' && <tr><td colSpan={9}><Empty title="Đang tải phản ánh…" /></td></tr>}
              {state === 'error' && (
                <tr><td colSpan={9}>
                  <Empty title="Không tải được phản ánh" hint={error} />
                  <div style={{ textAlign: 'center' }}><button className="btn btn-ghost" onClick={load}>Thử lại</button></div>
                </td></tr>
              )}
              {state === 'ready' && !filtered.length && (
                <tr><td colSpan={9}><Empty title="Chưa có phản ánh" hint="Phản ánh mới sẽ hiện ở đây." /></td></tr>
              )}
              {state === 'ready' && filtered.map((r) => (
                <tr key={r.id}>
                  <td>
                    <input type="checkbox" style={{ width: 'auto' }} checked={picked.includes(r.id)}
                      disabled={r.mergedIntoId != null} onChange={() => toggle(r.id)} aria-label={`Chọn phản ánh ${r.id}`} />
                  </td>
                  <td className="cell-main">PA-{String(r.id).padStart(4, '0')}</td>
                  <td>{r.householdCode ? `${r.householdCode} · ${r.apartmentNumber}` : '—'}</td>
                  <td>{r.residentName || '—'}</td>
                  <td>{enumLabel(CATEGORY, r.category)}</td>
                  <td><Badge text={(PRIORITY[r.priority] || [r.priority])[0]} tone={(PRIORITY[r.priority] || [])[1]} /></td>
                  <td>
                    <StatusBadge value={r.status} />
                    {r.mergedIntoId != null && <div style={{ color: 'var(--text-muted)', fontSize: 12 }}>Gộp vào PA-{String(r.mergedIntoId).padStart(4, '0')}</div>}
                  </td>
                  <td>{date(r.createdAt)}</td>
                  <td><div className="row-actions"><button className="mini-btn" onClick={() => setSelectedId(r.id)}>Chi tiết</button></div></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <TableFoot shown={state === 'ready' ? filtered.length : 0} total={rows.length} />
      </section>

      {merging && (
        <Modal title="Gộp phản ánh trùng" confirmText="Gộp" onClose={() => setMerging(false)} onConfirm={merge}>
          <FormGrid>
            <SelectField label="Giữ lại phản ánh" name="targetId" value=""
              options={[['', 'Chọn phản ánh đích…'], ...rows.filter((r) => picked.includes(r.id))
                .map((r) => [r.id, `PA-${String(r.id).padStart(4, '0')} · ${r.householdCode || ''} · ${String(r.content).slice(0, 40)}`])]} full />
          </FormGrid>
          <p style={{ color: 'var(--text-muted)' }}>Các phản ánh còn lại sẽ được đánh dấu đã gộp vào phản ánh này.</p>
        </Modal>
      )}

      {open && (
        <Modal title="Ghi nhận phản ánh" confirmText="Gửi" onClose={() => setOpen(false)} onConfirm={create}>
          <FormGrid>
            <SelectField label="Hộ gia đình" name="householdId" value=""
              options={[['', 'Chọn hộ…'], ...households.map((h) => [h.id, `${h.householdCode} · ${h.apartmentNumber} · ${h.ownerName}`])]} full />
            <SelectField label="Loại" name="category" value="OTHER" options={categoryOptions.map((o) => [o.value, o.label])} />
            <SelectField label="Ưu tiên" name="priority" value="MEDIUM" options={priorityOptions.map((o) => [o.value, o.label])} />
            <TextArea label="Nội dung" name="content" />
          </FormGrid>
        </Modal>
      )}
    </>
  )
}
