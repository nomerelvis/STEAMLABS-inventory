import { lazy, Suspense, useState } from 'react'
import { Link, NavLink, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { Alert, Button, Card, Field, Input, PageHeader, SkipLink, Spinner, ThemeProvider, ToastProvider, useToast } from 'steamlabsui'
import { Logo } from 'steamlabsui/logo'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import type { Role } from './api/types'
import { useAuth } from './auth/AuthProvider'
import { ProtectedRoute } from './routes/ProtectedRoute'

const InventoryPages = lazy(() => import('./features/InventoryPages').then((module) => ({
  default: module.InventoryPages,
})))

interface NavEntry {
  label: string
  to: string
  roles?: Role[]
}

const navigation: NavEntry[] = [
  { label: 'Overview', to: '/' },
  { label: 'Items', to: '/items' },
  { label: 'Stock movements', to: '/stock', roles: ['ADMIN', 'STORE_KEEPER'] },
  { label: 'Locations', to: '/locations' },
  { label: 'Loans', to: '/loans' },
  { label: 'Events', to: '/events' },
  { label: 'Reimbursements', to: '/reimbursements', roles: ['ADMIN', 'EVENTS_OFFICER'] },
  { label: 'Reports', to: '/reports', roles: ['ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER'] },
  { label: 'Administration', to: '/admin', roles: ['ADMIN'] },
]

function AppLayout() {
  const { user, signOut, authBypass } = useAuth()
  const { toast } = useToast()
  const [menuOpen, setMenuOpen] = useState(false)
  const location = useLocation()
  const navigate = useNavigate()
  const currentPage = navigation.find(({ to }) => (
    to === '/' ? location.pathname === '/' : location.pathname.startsWith(to)
  ))

  async function handleSignOut() {
    try {
      await signOut()
      navigate('/login', { replace: true })
    } catch (cause) {
      toast({
        title: 'Sign out failed',
        description: cause instanceof Error ? cause.message : 'Please try again.',
        tone: 'danger',
      })
      navigate('/login', { replace: true })
    }
  }

  return (
    <>
      <SkipLink href="#main-content">Skip to content</SkipLink>
      <div className="app-shell">
        <aside className={`sidebar ${menuOpen ? 'sidebar-open' : ''}`}>
          <Link className="brand" to="/" aria-label="STEAMLabs Africa inventory home">
            <Logo width={170} />
            <span>Inventory</span>
          </Link>
          <p className="nav-caption">WORKSPACE</p>
          <nav aria-label="Main navigation" className="main-nav">
            {navigation
              .filter((entry) => !entry.roles || (user && entry.roles.includes(user.role)))
              .map((entry) => (
                <NavLink
                  key={entry.to}
                  to={entry.to}
                  end={entry.to === '/'}
                  onClick={() => setMenuOpen(false)}
                  className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
                >
                  {entry.label}
                </NavLink>
              ))}
          </nav>
          <div className="sidebar-bottom">
            <div className="user-card">
              <span className="user-avatar" aria-hidden="true">{user?.name.slice(0, 1).toUpperCase()}</span>
              <span className="user-details">
                <strong>{user?.name}</strong>
                <span>{user?.role.replaceAll('_', ' ').toLowerCase()}</span>
              </span>
            </div>
            {authBypass
              ? <p className="nav-caption">Local development auth bypass</p>
              : <Button variant="ghost" onClick={handleSignOut}>Sign out</Button>}
          </div>
        </aside>
        {menuOpen && <button className="sidebar-backdrop" aria-label="Close navigation" onClick={() => setMenuOpen(false)} />}
        <div className="main-column">
          <header className="topbar">
            <Button className="mobile-menu" variant="ghost" aria-label="Open navigation" onClick={() => setMenuOpen(true)}>Menu</Button>
            <div className="breadcrumb-text">STEAMLabs Africa <span>/</span> {currentPage?.label ?? 'Inventory'}</div>
            <span className="topbar-date">Nairobi, Kenya</span>
          </header>
          <main id="main-content" className="page-content">
            <Outlet />
          </main>
        </div>
      </div>
    </>
  )
}

const loginSchema = z.object({
  username: z.string().trim().min(1, 'Enter your username.'),
  password: z.string().min(1, 'Enter your password.'),
})
type LoginValues = z.infer<typeof loginSchema>

function LoginPage() {
  const { signIn, error: sessionError, loading } = useAuth()
  const [error, setError] = useState<string | null>(null)
  const location = useLocation()
  const navigate = useNavigate()
  const form = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { username: '', password: '' },
  })

  if (loading) return <div className="screen-center" role="status"><Spinner label="Checking your session" /></div>

  async function submit(values: LoginValues) {
    setError(null)
    try {
      await signIn(values.username, values.password)
      const state = location.state as { from?: string } | null
      navigate(state?.from ?? '/', { replace: true })
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Sign in failed. Please try again.')
    }
  }

  return (
    <main className="login-page">
      <section className="login-brand-panel">
        <Logo width={212} variant="white" />
        <p>Equipment, ready for<br />every possibility.</p>
        <span>STEAMLabs Africa · Nairobi</span>
      </section>
      <section className="login-form-panel">
        <Card className="login-card">
          <div className="login-heading">
            <Logo width={160} />
            <PageHeader title="Welcome back" description="Sign in to manage your inventory workspace." />
          </div>
          {(error || sessionError) && (
            <Alert tone="danger" title="Unable to sign in">{error ?? sessionError}</Alert>
          )}
          <form className="form-stack" onSubmit={form.handleSubmit(submit)} noValidate>
            <Field label="Username" required error={form.formState.errors.username?.message}>
              <Input autoComplete="username" {...form.register('username')} />
            </Field>
            <Field label="Password" required error={form.formState.errors.password?.message}>
              <Input type="password" autoComplete="current-password" {...form.register('password')} />
            </Field>
            <Button type="submit" variant="primary" loading={form.formState.isSubmitting}>Sign in</Button>
          </form>
          <p className="login-note">Access is managed by your STEAMLabs administrator.</p>
        </Card>
      </section>
    </main>
  )
}

function ForbiddenPage() {
  return (
    <section className="narrow-page">
      <PageHeader title="Access restricted" description="Your account does not have permission to open this page." />
      <Button asChild variant="outline"><Link to="/">Return to overview</Link></Button>
    </section>
  )
}

const adminRoles: Role[] = ['ADMIN']
const stockRoles: Role[] = ['ADMIN', 'STORE_KEEPER']
const eventRoles: Role[] = ['ADMIN', 'EVENTS_OFFICER']
const reportRoles: Role[] = ['ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER']

export function App() {
  const { authBypass } = useAuth()

  return (
    <ThemeProvider className="app-theme">
      <ToastProvider>
        <Suspense fallback={<div className="screen-center" role="status"><Spinner label="Loading page" /></div>}>
          <Routes>
            <Route path="/login" element={authBypass ? <Navigate to="/" replace /> : <LoginPage />} />
            <Route path="/forbidden" element={<ForbiddenPage />} />
            <Route element={<ProtectedRoute />}>
              <Route element={<AppLayout />}>
                <Route path="/" element={<InventoryPages page="dashboard" />} />
                <Route path="/items" element={<InventoryPages page="items" />} />
                <Route path="/items/:id" element={<InventoryPages page="item-detail" />} />
                <Route element={<ProtectedRoute roles={stockRoles} />}>
                  <Route path="/stock" element={<InventoryPages page="stock" />} />
                </Route>
                <Route path="/locations" element={<InventoryPages page="locations" />} />
                <Route path="/locations/:id" element={<InventoryPages page="location-detail" />} />
                <Route path="/loans" element={<InventoryPages page="loans" />} />
                <Route path="/events" element={<InventoryPages page="events" />} />
                <Route path="/events/:id" element={<InventoryPages page="event-detail" />} />
                <Route element={<ProtectedRoute roles={eventRoles} />}>
                  <Route path="/reimbursements" element={<InventoryPages page="claims" />} />
                </Route>
                <Route element={<ProtectedRoute roles={reportRoles} />}>
                  <Route path="/reports" element={<InventoryPages page="reports" />} />
                </Route>
                <Route element={<ProtectedRoute roles={adminRoles} />}>
                  <Route path="/admin" element={<InventoryPages page="admin" />} />
                </Route>
              </Route>
            </Route>
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Suspense>
      </ToastProvider>
    </ThemeProvider>
  )
}
