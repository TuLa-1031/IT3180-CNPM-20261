import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../../../App'
import { Badge, Empty, FormGrid, PageHead, SelectField, StatusBadge, TableFoot, TextArea } from '../../../components/ui'
import { date, datetime, enumLabel } from '../../../lib/format'
import { feedbacksApi } from '../api'
import { CATEGORY, PRIORITY, categoryOptions, priorityOptions } from '../constants'

// Cư dân: gửi phản ánh và theo dõi các phản ánh do chính mình gửi.
export default function MyFeedbacks() {
  const { notify } = useApp()
  const [rows, setRows] = useState([])
  const [state, setState] = useState('loading') // loading | ready | error
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const load = useCallback(() => {
    setState('loading')
    feedbacksApi.list({ size: 100 })
      .then((data) => { setRows(data); setState('ready') })
      .catch((err) => { setError(err.message); setState('error') })
  }, [])

  useEffect(() => { load() }, [load])

  const submit = (e) => {
    e.preventDefault()
    const formEl = e.currentTarget
    const form = Object.fromEntries(new FormData(formEl))
    const content = String(form.content || '').trim()
    if (!content) { notify('Nhập nội dung phản ánh', 'err'); return }
    setSaving(true)
    // Không gửi householdId/residentId: server lấy từ tài khoản đăng nhập.
    feedbacksApi.create({ category: form.category, priority: form.priority, content })
      .then(() => {
        notify('Đã gửi phản ánh, ban quản lý sẽ phản hồi sớm')
        formEl.reset()
        load()
      })
      .catch((err) => notify(err.fieldErrors?.[0]?.message || err.message, 'err'))
      .finally(() => setSaving(false))
  }

  return (
    <>
      <PageHead title="Phản ánh" sub="Gửi và theo dõi phản ánh của bạn" />

      <section className="card" style={{ padding: 20, marginBottom: 18 }}>
        <h3 style={{ margin: '0 0 12px' }}>Gửi phản ánh mới</h3>
        <form onSubmit={submit}>
          <FormGrid>
            <SelectField label="Loại" name="category" value="OTHER" options={categoryOptions.map((o) => [o.value, o.label])} />
            <SelectField label="Ưu tiên" name="priority" value="MEDIUM" options={priorityOptions.map((o) => [o.value, o.label])} />
            <TextArea label="Nội dung" name="content" />
          </FormGrid>
          <div style={{ marginTop: 14 }}>
            <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Đang gửi…' : 'Gửi phản ánh'}</button>
          </div>
        </form>
      </section>

      <section className="card">
        <div style={{ padding: '16px 20px 0' }}><h3 style={{ margin: 0 }}>Phản ánh của bạn</h3></div>
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr><th>Mã</th><th>Loại</th><th>Nội dung</th><th>Trạng thái</th><th>Ngày</th><th>Trả lời</th></tr>
            </thead>
            <tbody>
              {state === 'loading' && <tr><td colSpan={6}><Empty title="Đang tải phản ánh…" /></td></tr>}
              {state === 'error' && (
                <tr><td colSpan={6}>
                  <Empty title="Không tải được phản ánh" hint={error} />
                  <div style={{ textAlign: 'center' }}><button className="btn btn-ghost" onClick={load}>Thử lại</button></div>
                </td></tr>
              )}
              {state === 'ready' && !rows.length && (
                <tr><td colSpan={6}><Empty title="Bạn chưa gửi phản ánh nào" hint="Điền biểu mẫu phía trên để gửi phản ánh." /></td></tr>
              )}
              {state === 'ready' && rows.map((r) => (
                <tr key={r.id}>
                  <td className="cell-main">PA-{String(r.id).padStart(4, '0')}</td>
                  <td>
                    {enumLabel(CATEGORY, r.category)}
                    <div><Badge text={(PRIORITY[r.priority] || [r.priority])[0]} tone={(PRIORITY[r.priority] || [])[1]} /></div>
                  </td>
                  <td style={{ maxWidth: 320, whiteSpace: 'normal' }}>{r.content}</td>
                  <td>
                    <StatusBadge value={r.status} />
                    {r.mergedIntoId != null && (
                      <div style={{ color: 'var(--text-muted)', fontSize: 12 }}>Gộp vào PA-{String(r.mergedIntoId).padStart(4, '0')}</div>
                    )}
                  </td>
                  <td>{date(r.createdAt)}</td>
                  <td style={{ maxWidth: 280, whiteSpace: 'normal' }}>
                    {r.response ? (
                      <>
                        {r.response}
                        <div style={{ color: 'var(--text-muted)', fontSize: 12 }}>{datetime(r.respondedAt)}</div>
                      </>
                    ) : <span style={{ color: 'var(--text-muted)' }}>Chưa có phản hồi</span>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <TableFoot shown={state === 'ready' ? rows.length : 0} total={rows.length} />
      </section>
    </>
  )
}
