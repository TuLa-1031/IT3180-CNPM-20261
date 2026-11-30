import { useCallback, useEffect, useState } from 'react'
import { useApp } from '../../../App'
import { Modal } from '../../../components/Modal'
import { Badge, Empty, FormGrid, KV, PageHead, StatusBadge, TextArea } from '../../../components/ui'
import { datetime } from '../../../lib/format'
import { feedbacksApi } from '../api'
import { CATEGORY, PRIORITY } from '../constants'

export default function FeedbackDetail({ id, onBack }) {
  const { notify } = useApp()
  const [item, setItem] = useState(null)
  const [state, setState] = useState('loading')
  const [error, setError] = useState('')
  const [replying, setReplying] = useState(false)

  const load = useCallback(() => {
    setState('loading')
    feedbacksApi.get(id)
      .then((data) => { setItem(data); setState('ready') })
      .catch((err) => { setError(err.message); setState('error') })
  }, [id])

  useEffect(() => { load() }, [load])

  const run = (promise, okMessage) => promise
    .then(() => { notify(okMessage); setReplying(false); load() })
    .catch((err) => notify(err.fieldErrors?.[0]?.message || err.message, 'err'))

  const accept = () => run(feedbacksApi.action('status', id, { status: 'IN_PROGRESS' }), 'Đã nhận xử lý')

  const respond = (form) => {
    if (!String(form.response || '').trim()) { notify('Nhập nội dung phản hồi', 'err'); return false }
    run(feedbacksApi.action('respond', id, { response: form.response.trim() }), 'Đã gửi phản hồi')
    return false
  }

  const back = <button className="btn btn-ghost" onClick={onBack}>← Quay lại danh sách</button>

  if (state === 'loading') return <><PageHead title="Chi tiết phản ánh" sub="">{back}</PageHead><Empty title="Đang tải…" /></>
  if (state === 'error') {
    return <><PageHead title="Chi tiết phản ánh" sub="">{back}</PageHead><Empty title="Không tải được phản ánh" hint={error} /></>
  }

  const [priorityText, priorityTone] = PRIORITY[item.priority] || [item.priority, 'gray']

  return (
    <>
      <PageHead title={`Phản ánh PA-${String(item.id).padStart(4, '0')}`} sub={CATEGORY[item.category] || item.category}>
        {back}
        {item.status === 'NEW' && <button className="btn btn-primary" onClick={accept}>Nhận xử lý</button>}
        {(item.status === 'NEW' || item.status === 'IN_PROGRESS') && (
          <button className="btn btn-primary" onClick={() => setReplying(true)}>Phản hồi</button>
        )}
      </PageHead>

      <section className="card" style={{ padding: 20 }}>
        <KV pairs={[
          ['Hộ', item.householdCode ? `${item.householdCode} · ${item.apartmentNumber}` : '—'],
          ['Người gửi', item.residentName || '—'],
          ['Ưu tiên', <Badge key="p" text={priorityText} tone={priorityTone} />],
          ['Trạng thái', <StatusBadge key="s" value={item.status} />],
          ['Ngày gửi', datetime(item.createdAt)],
          ['Nội dung', item.content],
          ['Người trả lời', item.respondedBy ? `Tài khoản #${item.respondedBy}` : '—'],
          ['Thời gian trả lời', datetime(item.respondedAt)],
          ['Nội dung trả lời', item.response || '—']
        ]} />
      </section>

      {replying && (
        <Modal title="Phản hồi phản ánh" confirmText="Gửi phản hồi" onClose={() => setReplying(false)} onConfirm={respond}>
          <FormGrid><TextArea label="Nội dung phản hồi" name="response" /></FormGrid>
        </Modal>
      )}
    </>
  )
}
