import { useState } from 'react'
import { useApp } from '../App'
import { Badge, Field, FormGrid, Icon, PageHead } from '../components/ui'
import { STATUS } from '../lib/format'

const EMPTY_PASSWORD = { old: '', next: '', confirm: '' }

export default function Account() {
  const { user, changePassword } = useApp()
  const [password, setPassword] = useState(EMPTY_PASSWORD)
  const [saving, setSaving] = useState(false)
  const role = STATUS[user.role] || [user.role, 'blue']
  const savePassword = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      if (await changePassword(password)) setPassword(EMPTY_PASSWORD)
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <PageHead title="Tài khoản" sub="Thông tin cá nhân và đổi mật khẩu" />
      <div className="grid grid-2">
        <section className="card">
          <div className="card-head"><div><h3>Thông tin cá nhân</h3>
            <p>Thông tin do Ban quản trị cập nhật</p></div>
            <Badge text={role[0]} tone={role[1]} /></div>
          <div className="card-body">
            <FormGrid>
              <Field label="Tên đăng nhập" name="username" value={user.username} disabled full />
              <Field label="Họ và tên" name="fullName" value={user.fullName} disabled full />
              <Field label="Email" name="email" value={user.email || ''} disabled />
              <Field label="Điện thoại" name="phone" value={user.phone || ''} disabled />
              <Field label="Vai trò" name="role" value={role[0]} disabled full />
            </FormGrid>
            <p className="hint" style={{ marginTop: 14 }}>
              Cần thay đổi họ tên, email hoặc số điện thoại? Liên hệ quản trị viên.
            </p>
          </div>
        </section>
        <section className="card">
          <div className="card-head"><div><h3>Đổi mật khẩu</h3><p>Mật khẩu mới tối thiểu 6 ký tự</p></div></div>
          <form className="card-body" onSubmit={savePassword}>
            <div className="field"><label htmlFor="pw-old">Mật khẩu hiện tại</label>
              <input id="pw-old" name="old" type="password" autoComplete="current-password" required value={password.old}
                onChange={(e) => setPassword({ ...password, old: e.target.value })} /></div>
            <div className="field" style={{ marginTop: 14 }}><label htmlFor="pw-new">Mật khẩu mới</label>
              <input id="pw-new" name="next" type="password" autoComplete="new-password" minLength={6} required value={password.next}
                onChange={(e) => setPassword({ ...password, next: e.target.value })} /></div>
            <div className="field" style={{ marginTop: 14 }}><label htmlFor="pw-confirm">Xác nhận mật khẩu mới</label>
              <input id="pw-confirm" name="confirm" type="password" autoComplete="new-password" minLength={6} required value={password.confirm}
                onChange={(e) => setPassword({ ...password, confirm: e.target.value })} /></div>
            <div style={{ marginTop: 20, textAlign: 'right' }}>
              <button type="submit" className="btn btn-ghost" disabled={saving}>
                <Icon name="check" size={16} />{saving ? 'Đang cập nhật…' : 'Cập nhật mật khẩu'}
              </button>
            </div>
          </form>
        </section>
      </div>
    </>
  )
}
