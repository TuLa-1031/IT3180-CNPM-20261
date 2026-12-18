import { useEffect, useState } from 'react'
import { Empty, KV, PageHead, StatusBadge } from '../../../components/ui'
import { householdsApi, residentsApi } from '../api'
import { date } from '../../../lib/format'

export default function MyHousehold() {
  const [household, setHousehold] = useState(null)
  const [resident, setResident] = useState(null)
  const [members, setMembers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([householdsApi.me(), residentsApi.me(), householdsApi.residentsMe()])
      .then(([householdRow, residentRow, memberRows]) => {
        if (active) {
          setHousehold(householdRow)
          setResident(residentRow)
          setMembers(memberRows || [])
        }
      })
      .catch((requestError) => {
        if (active) setError(requestError.message || 'Không tải được thông tin hộ của bạn')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  return (
    <>
      <PageHead title="Hộ của tôi" sub="Thông tin hộ gia đình và nhân khẩu của bạn" />
      {loading ? (
        <section className="card"><div style={{ padding: 20 }}>Đang tải thông tin hộ gia đình…</div></section>
      ) : error ? (
        <section className="card"><div style={{ padding: 20, color: 'var(--red)' }}>{error}</div></section>
      ) : !household ? (
        <section className="card"><Empty title="Chưa có thông tin hộ gia đình" /></section>
      ) : (
        <section className="card" style={{ padding: 20 }}>
          <KV pairs={[
            ['Mã hộ', household.householdCode],
            ['Căn hộ', household.apartmentNumber],
            ['Tầng', household.floor],
            ['Diện tích', `${household.area} m²`],
            ['Chủ hộ', household.ownerName],
            ['Ngày vào ở', date(household.moveInDate)],
            ['Trạng thái', <StatusBadge value={household.status} />]
          ]} />
          {resident && (
            <>
              <h3 style={{ margin: '24px 0 12px' }}>Thông tin nhân khẩu của bạn</h3>
              <KV pairs={[
                ['Họ tên', resident.fullName],
                ['Quan hệ', resident.relationshipToOwner],
                ['Ngày sinh', date(resident.dateOfBirth)],
                ['CCCD/CMND', resident.identityCard || '—'],
                ['Nghề nghiệp', resident.occupation || '—'],
                ['Quê quán', resident.hometown || '—'],
                ['Trạng thái', <StatusBadge value={resident.residenceStatus} />]
              ]} />
            </>
          )}

          {members.length > 0 && (
            <>
              <h3 style={{ margin: '24px 0 12px' }}>Thành viên trong hộ ({members.length})</h3>
              <div className="table-wrap">
                <table className="data">
                  <thead><tr><th>Họ tên</th><th>Quan hệ</th><th>Ngày sinh</th><th>Trạng thái</th></tr></thead>
                  <tbody>
                    {members.map((member) => (
                      <tr key={member.id}>
                        <td className="cell-main">
                          {member.fullName}
                          {member.id === resident?.id && (
                            <span style={{ color: 'var(--text-muted)', fontSize: 12 }}> · Bạn</span>
                          )}
                        </td>
                        <td>{member.relationshipToOwner}</td>
                        <td>{date(member.dateOfBirth)}</td>
                        <td><StatusBadge value={member.residenceStatus} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}
        </section>
      )}
    </>
  )
}
