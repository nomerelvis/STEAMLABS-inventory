import type {
  ApiRoutes,
  AuditEntry,
  ClaimDecision,
  DashboardSummary,
  EventRecord,
  EventDetail,
  InventoryApi,
  InventoryItem,
  ItemInput,
  ListQuery,
  Loan,
  LoanInput,
  Location,
  LocationDetail,
  MovementInput,
  ReimbursementClaim,
  Session,
  StockMovement,
  User,
  UserInput,
} from './types'
import { adaptPage } from './types'

export const apiRoutes: ApiRoutes = {
  login: '/auth/login',
  refresh: '/auth/refresh',
  logout: '/auth/logout',
  dashboard: '/dashboard',
  items: '/items',
  item: (id) => `/items/${encodeURIComponent(id)}`,
  itemArchive: (id) => `/items/${encodeURIComponent(id)}/archive`,
  movements: '/stock/movements',
  locations: '/locations',
  location: (id) => `/locations/${encodeURIComponent(id)}`,
  loans: '/loans',
  loanCheckIn: (id) => `/loans/${encodeURIComponent(id)}/check-in`,
  events: '/events',
  event: (id) => `/events/${encodeURIComponent(id)}`,
  claims: '/reimbursements',
  claimApprove: (id) => `/reimbursements/${encodeURIComponent(id)}/approve`,
  claimReject: (id) => `/reimbursements/${encodeURIComponent(id)}/reject`,
  claimMarkPaid: (id) => `/reimbursements/${encodeURIComponent(id)}/pay`,
  users: '/admin/users',
  audit: '/admin/audit',
  report: '/reports/inventory.csv',
}

const API_ROOT = '/api/v1'

export class ApiError extends Error {
  readonly status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export class HttpInventoryApi implements InventoryApi {
  private accessToken: string | null = null
  private sessionExpiredHandler: (() => void) | null = null

  private readonly routes: ApiRoutes
  private readonly baseUrl: string

  constructor(routes: ApiRoutes = apiRoutes, baseUrl = API_ROOT) {
    this.routes = routes
    this.baseUrl = baseUrl
  }

  setSession(session: Session | null) {
    this.accessToken = session?.accessToken ?? null
  }

  setSessionExpiredHandler(handler: (() => void) | null) {
    this.sessionExpiredHandler = handler
  }

  private async request(
    path: string,
    init: RequestInit = {},
    retry = true,
  ): Promise<Response> {
    const headers = new Headers(init.headers)
    if (this.accessToken && path !== this.routes.refresh) {
      headers.set('Authorization', `Bearer ${this.accessToken}`)
    }
    if (init.body && !(init.body instanceof FormData)) {
      headers.set('Content-Type', 'application/json')
    }

    const response = await fetch(`${this.baseUrl}${path}`, {
      ...init,
      headers,
      credentials: 'include',
    })

    if (response.status === 401 && retry && path !== this.routes.refresh) {
      try {
        const session = await this.refresh()
        this.setSession(session)
        return this.request(path, init, false)
      } catch (error) {
        this.setSession(null)
        this.sessionExpiredHandler?.()
        throw error
      }
    }

    if (response.status === 401 && !retry && path !== this.routes.refresh) {
      this.setSession(null)
      this.sessionExpiredHandler?.()
    }

    if (!response.ok) {
      const message = await response.text()
      throw new ApiError(message || `Request failed (${response.status})`, response.status)
    }
    return response
  }

  private async send<T>(
    path: string,
    init: RequestInit = {},
    retry = true,
  ): Promise<T> {
    const response = await this.request(path, init, retry)
    if (response.status === 204) return undefined as T
    return response.json() as Promise<T>
  }

  private listPath(path: string, query: ListQuery) {
    const params = new URLSearchParams({
      page: String(query.page),
      pageSize: String(query.pageSize),
    })
    if (query.search) params.set('search', query.search)
    if (query.status) params.set('status', query.status)
    return `${path}?${params.toString()}`
  }

  login(email: string, password: string) {
    return this.send<Session>(this.routes.login, {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }, false)
  }

  refresh() {
    return this.send<Session>(this.routes.refresh, { method: 'POST' }, false)
  }

  async logout() {
    try {
      await this.send<void>(this.routes.logout, { method: 'POST' }, false)
    } finally {
      this.setSession(null)
    }
  }

  getDashboard() {
    return this.send<DashboardSummary>(this.routes.dashboard)
  }

  getItems(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.items, query)).then(adaptPage<InventoryItem>)
  }

  getItem(id: string) {
    return this.send<InventoryItem>(this.routes.item(id))
  }

  saveItem(input: ItemInput, id?: string) {
    return this.send<InventoryItem>(id ? this.routes.item(id) : this.routes.items, {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(input),
    })
  }

  archiveItem(id: string) {
    return this.send<void>(this.routes.itemArchive(id), { method: 'POST' })
  }

  getMovements(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.movements, query)).then(adaptPage<StockMovement>)
  }

  createMovement(input: MovementInput) {
    return this.send<StockMovement>(this.routes.movements, {
      method: 'POST',
      body: JSON.stringify(input),
    })
  }

  getLocations(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.locations, query)).then(adaptPage<Location>)
  }

  getLocation(id: string) {
    return this.send<LocationDetail>(this.routes.location(id))
  }

  getLoans(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.loans, query)).then(adaptPage<Loan>)
  }

  createLoan(input: LoanInput) {
    return this.send<Loan>(this.routes.loans, { method: 'POST', body: JSON.stringify(input) })
  }

  checkInLoan(id: string) {
    return this.send<Loan>(this.routes.loanCheckIn(id), { method: 'POST' })
  }

  getEvents(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.events, query)).then(adaptPage<EventRecord>)
  }

  getEvent(id: string) {
    return this.send<EventDetail>(this.routes.event(id))
  }

  getClaims(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.claims, query)).then(adaptPage<ReimbursementClaim>)
  }

  decideClaim(id: string, decision: 'approve' | 'reject' | 'pay', input: ClaimDecision) {
    const path = decision === 'approve'
      ? this.routes.claimApprove(id)
      : decision === 'reject'
        ? this.routes.claimReject(id)
        : this.routes.claimMarkPaid(id)
    return this.send<ReimbursementClaim>(path, {
      method: 'POST',
      body: JSON.stringify(input),
    })
  }

  getUsers(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.users, query)).then(adaptPage<User>)
  }

  saveUser(input: UserInput) {
    return this.send<User>(this.routes.users, { method: 'POST', body: JSON.stringify(input) })
  }

  getAudit(query: ListQuery) {
    return this.send<unknown>(this.listPath(this.routes.audit, query)).then(adaptPage<AuditEntry>)
  }

  async getReportCsv() {
    const response = await this.request(this.routes.report, { headers: { Accept: 'text/csv' } })
    return response.blob()
  }
}

export const api = new HttpInventoryApi()
