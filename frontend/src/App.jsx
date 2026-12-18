import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { HashRouter, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { apiClient } from './lib/apiClient'
import { canStaffAccess, clearToken, getToken, isResidentRole, isStaffRole, isTokenExpired, roleHome, setToken } from './lib/auth'
import { ToastHost } from './components/Toast'
import AdminLayout from './app/AdminLayout'
import ResidentLayout from './app/ResidentLayout'
import Login from './pages/Login'
import Register from './pages/Register'
import Dashboard from './pages/Dashboard'
import Households from './pages/Households'
import Residents from './pages/Residents'
import Changes from './pages/Changes'
import Fees from './pages/Fees'
import Payments from './pages/Payments'
import Vehicles from './pages/Vehicles'
import Bills from './pages/Bills'
import Statistics from './pages/Statistics'
import Account from './pages/Account'
import Users from './pages/Users'
import ResidentHome from './app/ResidentHome'
import NotificationsPage from './features/notifications/pages/NotificationsPage'
import FeedbackList from './features/feedbacks/pages/FeedbackList'
import MyFeedbacks from './features/feedbacks/pages/MyFeedbacks'
import EquipmentList from './features/maintenance/pages/EquipmentList'
import ScheduleList from './features/maintenance/pages/ScheduleList'
import TaskList from './features/maintenance/pages/TaskList'
import MyTasks from './features/maintenance/pages/MyTasks'
import MaintenanceHistory from './features/maintenance/pages/MaintenanceHistory'
import TemplatePage from './features/_template/pages/TemplatePage'
import MyHousehold from './features/households/pages/MyHousehold'
import MyBills from './features/fees/pages/MyBills'
import VehicleRegistrations from './features/vehicles/pages/VehicleRegistrations'
import ParkingCards from './features/vehicles/pages/ParkingCards'
import MyRegistration from './features/vehicles/pages/MyRegistration'

const AppCtx = createContext(null)
export const useApp = () => useContext(AppCtx)

function AppProvider({ children }) {
  const [user, setUser] = useState(null)
  const [authReady, setAuthReady] = useState(false)
  const [toasts, setToasts] = useState([])
  const [globalSearch, setGlobalSearch] = useState('')
  const [paymentFeeFilter, setPaymentFeeFilter] = useState('')
  const navigate = useNavigate()

  const notify = (message, tone = 'ok') => {
    const id = Date.now() + Math.random()
    setToasts((prev) => [...prev, { id, message, tone }])
    setTimeout(() => setToasts((prev) => prev.filter((toast) => toast.id !== id)), 3600)
  }

  // Khôi phục phiên từ token: hỏi /auth/me để chắc tài khoản còn hiệu lực.
  useEffect(() => {
    let alive = true
    const token = getToken()
    if (!token || isTokenExpired(token)) {
      clearToken()
      setAuthReady(true)
      return undefined
    }
    apiClient.request('/auth/me')
      .then((profile) => { if (alive) setUser(profile) })
      .catch(() => { if (alive) { clearToken(); setUser(null) } })
      .finally(() => { if (alive) setAuthReady(true) })
    return () => { alive = false }
  }, [])

  // Token hết hạn ở bất kỳ request nào -> thoát phiên, đưa về trang đăng nhập.
  const sessionExpired = useCallback(() => {
    clearToken()
    setUser(null)
    setAuthReady(true)
    navigate('/login', { replace: true })
  }, [navigate])

  useEffect(() => {
    window.addEventListener('bluemoon:unauthorized', sessionExpired)
    return () => window.removeEventListener('bluemoon:unauthorized', sessionExpired)
  }, [sessionExpired])

  const login = async (username, password) => {
    const result = await apiClient.request('/auth/login', {
      method: 'POST',
      body: { username, password }
    })
    setToken(result.token)
    setUser(result.user)
    notify(`Chào mừng ${result.user.fullName}`)
    return result.user
  }

  const logout = () => {
    clearToken()
    setUser(null)
    notify('Đã đăng xuất', 'info')
    navigate('/login', { replace: true })
  }

  const changePassword = async (form) => {
    if (form.next !== form.confirm) {
      notify('Mật khẩu xác nhận không khớp', 'err')
      return false
    }
    try {
      await apiClient.request('/auth/password', {
        method: 'PUT',
        body: { oldPassword: form.old, newPassword: form.next }
      })
      notify('Đã đổi mật khẩu')
      return true
    } catch (err) {
      notify(err.message || 'Không đổi được mật khẩu', 'err')
      return false
    }
  }

  const value = {
    user, authReady, toasts,
    globalSearch, setGlobalSearch, paymentFeeFilter, setPaymentFeeFilter,
    notify, login, logout, sessionExpired, changePassword
  }

  return <AppCtx.Provider value={value}>{children}</AppCtx.Provider>
}

function Protected({ role, children }) {
  const { user, authReady, sessionExpired } = useApp()
  const location = useLocation()
  const token = getToken()
  const validSession = Boolean(token) && !isTokenExpired(token)

  useEffect(() => {
    if (authReady && user && !validSession) sessionExpired()
  }, [authReady, user, validSession, sessionExpired])

  if (!authReady) return <div className="loading">Đang kiểm tra đăng nhập…</div>
  if (!user || !validSession) return <Navigate to="/login" replace />
  if (role === 'staff' && !isStaffRole(user.role)) return <Navigate to="/resident" replace />
  if (role === 'staff' && !canStaffAccess(user.role, location.pathname)) {
    return <Navigate to={roleHome(user.role)} replace />
  }
  if (role === 'resident' && !isResidentRole(user.role)) return <Navigate to="/admin" replace />
  return children
}

function HomeRedirect() {
  const { user, authReady } = useApp()
  if (!authReady) return <div className="loading">Đang kiểm tra đăng nhập…</div>
  return <Navigate to={user ? roleHome(user.role) : '/login'} replace />
}

function Placeholder({ title, sub }) {
  return (
    <TemplatePage
      title={title}
      sub={sub}
      initialRows={[]}
      readOnly
      emptyTitle="Màn hình đang được hoàn thiện"
      emptyHint="Phân hệ này sẽ được nối API ở giai đoạn sau."
    />
  )
}

function AppRoutes() {
  const { toasts } = useApp()
  return (
    <>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/" element={<HomeRedirect />} />

        {/* Khung nhân viên: route phẳng theo path đã chốt cho từng UC. */}
        <Route element={<Protected role="staff"><AdminLayout /></Protected>}>
          <Route path="/admin" element={<Dashboard />} />
          <Route path="/statistics" element={<Statistics />} />
          <Route path="/households" element={<Households />} />
          <Route path="/residents" element={<Residents />} />
          <Route path="/changes" element={<Changes />} />
          <Route path="/fees" element={<Fees />} />
          <Route path="/payments" element={<Payments />} />
          <Route path="/bills" element={<Bills />} />
          <Route path="/feedbacks" element={<FeedbackList />} />
          <Route path="/equipment" element={<EquipmentList />} />
          <Route path="/maintenance" element={<Navigate to="/maintenance-tasks" replace />} />
          <Route path="/maintenance-schedules" element={<ScheduleList />} />
          <Route path="/maintenance-tasks" element={<TaskList />} />
          <Route path="/my-tasks" element={<MyTasks />} />
          <Route path="/maintenance-history" element={<MaintenanceHistory />} />
          <Route path="/vehicles" element={<Vehicles />} />
          <Route path="/vehicles/registrations" element={<VehicleRegistrations />} />
          <Route path="/vehicles/cards" element={<ParkingCards />} />
          <Route path="/account" element={<Account />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/template" element={<TemplatePage />} />
          <Route path="/users" element={<Users />} />
        </Route>

        <Route path="/resident" element={<Protected role="resident"><ResidentLayout /></Protected>}>
          <Route index element={<ResidentHome />} />
          <Route path="household" element={<MyHousehold />} />
          <Route path="bills" element={<MyBills />} />
          <Route path="feedbacks" element={<MyFeedbacks />} />
          <Route path="vehicles" element={<MyRegistration />} />
          <Route path="notifications" element={<NotificationsPage />} />
          <Route path="account" element={<Account />} />
        </Route>

        <Route path="*" element={<HomeRedirect />} />
      </Routes>
      <ToastHost toasts={toasts} />
    </>
  )
}

export default function App() {
  return (
    <HashRouter>
      <AppProvider>
        <AppRoutes />
      </AppProvider>
    </HashRouter>
  )
}
