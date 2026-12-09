import { useState } from 'react'
import { useApp } from '../App'
import { Badge, Field, FormGrid, Icon, PageHead } from '../components/ui'
import { STATUS } from '../lib/format'

const EMPTY_PASSWORD = { old: '', next: '', confirm: '' }

export default function Account() {
  const { user, updateProfile, changePassword } = useApp()
  const [profile, setProfile] = useState({ fullName: user.fullName, email: user.email || '', phone: user.phone || '' })
  const [password, setPassword] = useState(EMPTY_PASSWORD)
  const [saving, setSaving] = useState(false)
  const role = STATUS[user.role] || [user.role, 'blue']
  const isResident = user.role === 'RESIDENT'

  const saveProfile = (e) => {
    e.preventDefault()
    updateProfile(profile)
  }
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
            {isResident ? <p>Thông tin do Ban quản trị cập nhật</p> : <p>Chỉnh sửa thông tin hiển thị của bạn</p>}</div>
            <Badge text={role[0]} tone={role[1]} /></div>
          {isResident ? (
            <div className="card-body">
              <FormGrid>
                <Field label="Tên đăng nhập" name="username" value={user.username} disabled full />
                <Field label="Họ và tên" name="fullName" value={user.fullName} disabled full />
                <Field label="Email" name="email" value={user.email || ''} disabled />
                <Field label="Điện thoại" name="phone" value={user.phone || ''} disabled />
                <Field label="Vai trò" name="role" value={role[0]} disabled full />
              </FormGrid>
              <p className="hint" style={{ marginTop: 14 }}>
                Cần thay đổi họ tên, email hoặc số điện thoại? Liên hệ văn phòng Ban quản trị.
              </p>
            </div>
          ) : (
            <form className="card-body" onSubmit={saveProfile}>
              <FormGrid>
                <Field label="Tên đăng nhập" name="username" value={user.username} disabled full />
                <Field label="Họ và tên" name="fullName" value={profile.fullName}
                  onChange={(e) => setProfile({ ...profile, fullName: e.target.value })} required full />
                <Field label="Email" name="email" type="email" value={profile.email}
                  onChange={(e) => setProfile({ ...profile, email: e.target.value })} />
                <Field label="Điện thoại" name="phone" value={profile.phone}
                  onChange={(e) => setProfile({ ...profile, phone: e.target.value })} />
                <Field label="Chức vụ" name="role" value={role[0]} disabled full />
              </FormGrid>
              <div style={{ marginTop: 20, textAlign: 'right' }}><button type="submit" className="btn btn-primary">Lưu thông tin</button></div>
            </form>
          )}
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
