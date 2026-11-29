import type {
  ApiRoutes,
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
  LocationDetail,
  MovementInput,
  ReimbursementClaim,
  Session,
  StockMovement,
  StockLevelResponse,
  User,
  UserInput,
} from './types'
import type { Page } from './types'

export const apiRoutes: ApiRoutes = {
  login: '/auth/login',
  refresh: '/auth/refresh',
  logout: '/auth/logout',
  dashboard: '/dashboard/summary',
  items: '/items',
  item: (id) => `/items/${encodeURIComponent(id)}`,
  itemArchive: (id) => `/items/${encodeURIComponent(id)}/archive`,
  categories: '/categories',
  movements: '/stock/movements',
  stockLevels: '/stock/levels',
  locations: '/locations',
  location: (id) => `/locations/${encodeURIComponent(id)}`,
  loans: '/loans',
  loanCheckIn: (id) => `/loans/${encodeURIComponent(id)}/return`,
  events: '/events',
  event: (id) => `/events/${encodeURIComponent(id)}`,
  claims: '/reimbursements',
  claimApprove: (id) => `/reimbursements/${encodeURIComponent(id)}/approve`,
  claimReject: (id) => `/reimbursements/${encodeURIComponent(id)}/reject`,
  claimMarkPaid: (id) => `/reimbursements/${encodeURIComponent(id)}/mark-paid`,
  users: '/users',
  audit: '/audit-logs',
  report: '/reports/stock',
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

function adaptSession(payload: unknown): Session {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported login response.')
  }
  const response = payload as Record<string, unknown>
  const user = response.user
  if (typeof response.accessToken !== 'string' || typeof user !== 'object' || user === null) {
    throw new Error('The server returned an unsupported login response.')
  }
  const backendUser = user as Record<string, unknown>
  if (
    (typeof backendUser.id !== 'string' && typeof backendUser.id !== 'number')
    || typeof backendUser.username !== 'string'
    || typeof backendUser.email !== 'string'
    || typeof backendUser.fullName !== 'string'
    || typeof backendUser.role !== 'string'
  ) {
    throw new Error('The server returned an unsupported login response.')
  }
  return {
    accessToken: response.accessToken,
    user: {
      id: String(backendUser.id),
      name: backendUser.fullName,
      email: backendUser.email,
      role: backendUser.role as Session['user']['role'],
    },
  }
}

function adaptBackendPage<T>(payload: unknown): Page<T> {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned a collection in an unsupported format.')
  }
  const record = payload as Record<string, unknown>
  const items = record.content ?? record.items
  const page = record.page
  const pageSize = record.size ?? record.pageSize
  const totalItems = record.totalElements ?? record.totalItems
  if (
    !Array.isArray(items)
    || typeof page !== 'number'
    || typeof pageSize !== 'number'
    || typeof totalItems !== 'number'
  ) throw new Error('The server returned a collection in an unsupported format.')
  return { items: items as T[], page: page + 1, pageSize, totalItems }
}

function adaptItem(payload: unknown): InventoryItem {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported item response.')
  }
  const item = payload as Record<string, unknown>
  if (typeof item.id !== 'number' && typeof item.id !== 'string') {
    throw new Error('The server returned an unsupported item response.')
  }
  return {
    id: String(item.id),
    name: String(item.name ?? ''),
    sku: String(item.sku ?? ''),
    category: String(item.categoryName ?? ''),
    unit: String(item.unit ?? ''),
    quantity: 0,
    reorderLevel: Number(item.reorderLevel ?? 0),
    locationName: '',
    status: item.active === false ? 'ARCHIVED' : 'ACTIVE',
  }
}

function adaptMovement(payload: unknown): StockMovement {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported movement response.')
  }
  const movement = payload as Record<string, unknown>
  return {
    id: String(movement.id ?? ''),
    itemName: String(movement.itemName ?? ''),
    type: String(movement.type ?? 'RECEIVE') as StockMovement['type'],
    quantity: Number(movement.quantity ?? 0),
    fromLocation: movement.fromLocationId == null ? undefined : String(movement.fromLocationId),
    toLocation: movement.toLocationId == null ? undefined : String(movement.toLocationId),
    reference: String(movement.referenceId ?? ''),
    createdAt: String(movement.createdAt ?? ''),
  }
}

function adaptLocationDetail(payload: unknown, levels: StockLevelResponse[]): LocationDetail {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported location response.')
  }
  const location = payload as Record<string, unknown>
  const locationId = Number(location.id)
  const items = levels.map((level) => ({
    id: String(level.itemId),
    name: level.itemName,
    sku: level.sku,
    category: '',
    unit: '',
    quantity: level.quantity,
    reorderLevel: level.reorderLevel,
    locationName: level.locationName,
    status: level.quantity <= level.reorderLevel ? 'LOW_STOCK' as const : 'ACTIVE' as const,
  }))
  return {
    location: {
      id: String(location.id ?? ''),
      name: String(location.name ?? ''),
      type: String(location.type ?? ''),
      itemCount: items.length,
      totalUnits: items.reduce((total, item) => total + item.quantity, 0),
    },
    items: items.filter((item) => levels.some((level) => level.locationId === locationId
      && String(level.itemId) === item.id)),
  }
}

function adaptLoan(payload: unknown): Loan {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported loan response.')
  }
  const loan = payload as Record<string, unknown>
  const status = String(loan.status ?? 'OPEN')
  return {
    id: String(loan.id ?? ''),
    itemName: String(loan.itemName ?? ''),
    borrower: String(loan.borrowerName ?? loan.eventName ?? ''),
    eventName: loan.eventName == null ? undefined : String(loan.eventName),
    quantity: Number(loan.quantity ?? 0),
    dueDate: String(loan.dueAt ?? ''),
    status: status === 'OVERDUE' ? 'OVERDUE' : status === 'RETURNED' ? 'RETURNED' : 'ACTIVE',
  }
}

function adaptEvent(payload: unknown): EventRecord {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported event response.')
  }
  const event = payload as Record<string, unknown>
  const status = String(event.status ?? 'PLANNED')
  return {
    id: String(event.id ?? ''),
    name: String(event.name ?? ''),
    location: String(event.venue ?? ''),
    startDate: String(event.startsAt ?? ''),
    endDate: String(event.endsAt ?? ''),
    status: status === 'RUNNING' ? 'IN_PROGRESS' : status === 'CLOSED' ? 'COMPLETED' : 'UPCOMING',
    equipmentCount: 0,
  }
}

function adaptClaim(payload: unknown): ReimbursementClaim {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported reimbursement response.')
  }
  const claim = payload as Record<string, unknown>
  const status = String(claim.status ?? 'REQUESTED')
  return {
    id: String(claim.id ?? ''),
    eventName: String(claim.eventName ?? ''),
    claimant: String(claim.claimantName ?? ''),
    category: String(claim.category ?? ''),
    amount: Number(claim.amount ?? 0),
    status: status === 'REQUESTED' ? 'PENDING' : status as ReimbursementClaim['status'],
    paymentReference: claim.paymentReference == null ? undefined : String(claim.paymentReference),
    submittedAt: String(claim.requestedAt ?? ''),
  }
}

function adaptUser(payload: unknown): User {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned an unsupported user response.')
  }
  const user = payload as Record<string, unknown>
  return {
    id: String(user.id ?? ''),
    name: String(user.fullName ?? ''),
    email: String(user.email ?? ''),
    role: String(user.role ?? 'INSTRUCTOR') as User['role'],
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
      page: String(Math.max(0, query.page - 1)),
      size: String(query.pageSize),
    })
    if (query.search) params.set('search', query.search)
    if (query.status) params.set('status', query.status)
    return `${path}?${params.toString()}`
  }

  async login(username: string, password: string) {
    const response = await this.request(this.routes.login, {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    }, false)
    return adaptSession(await response.json())
  }

  async refresh() {
    const response = await this.request(this.routes.refresh, { method: 'POST' }, false)
    return adaptSession(await response.json())
  }

  async logout() {
    try {
      await this.send<void>(this.routes.logout, { method: 'POST' }, false)
    } finally {
      this.setSession(null)
    }
  }

  getDashboard() {
    return Promise.all([
      this.send<Record<string, unknown>>(this.routes.dashboard),
      this.getMovements({ page: 1, pageSize: 5 }),
    ]).then(([response, movements]) => ({
      itemCount: Number(response.totalItems ?? 0),
      lowStockCount: Number(response.lowStock ?? 0),
      overdueLoanCount: Number(response.overdueLoans ?? 0),
      upcomingEventCount: Number(response.upcomingEvents ?? 0),
      claimsAwaitingApproval: Number(response.claimsAwaitingApproval ?? 0),
      recentMovements: movements.items,
      recentAlerts: Array.isArray(response.recentAlerts)
        ? response.recentAlerts as DashboardSummary['recentAlerts']
        : [],
    }))
  }

  async getItems(query: ListQuery) {
    const result = await this.send<unknown>(this.listPath(this.routes.items, query))
    const page = adaptBackendPage<Record<string, unknown>>(result)
    return { ...page, items: page.items.map(adaptItem) }
  }

  async getItem(id: string) {
    return adaptItem(await this.send<unknown>(this.routes.item(id)))
  }

  async saveItem(input: ItemInput, id?: string) {
    const categories = adaptBackendPage<Record<string, unknown>>(
      await this.send<unknown>(`${this.routes.categories}?page=0&size=100`),
    ).items
    let category = categories.find((candidate) => candidate.name === input.category)
    if (!category) {
      category = await this.send<Record<string, unknown>>(this.routes.categories, {
        method: 'POST',
        body: JSON.stringify({ name: input.category }),
      })
    }
    const response = await this.send<unknown>(id ? this.routes.item(id) : this.routes.items, {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify({
        name: input.name,
        sku: input.sku,
        type: input.type ?? 'CONSUMABLE',
        unit: input.unit,
        reorderLevel: input.reorderLevel,
        categoryId: category.id,
      }),
    })
    return adaptItem(response)
  }

  archiveItem(id: string) {
    return this.send<void>(this.routes.itemArchive(id), { method: 'PUT' })
  }

  async getMovements(query: ListQuery) {
    const page = adaptBackendPage<Record<string, unknown>>(
      await this.send<unknown>(this.listPath(this.routes.movements, query)),
    )
    return { ...page, items: page.items.map(adaptMovement) }
  }

  async createMovement(input: MovementInput) {
    if (input.type === 'ADJUST') {
      throw new Error('Adjust movements require the adjustment API form.')
    }
    const action = input.type === 'RECEIVE' ? 'receive'
      : input.type === 'ISSUE' ? 'issue'
        : input.type === 'RETURN' ? 'return'
          : 'transfer'
    const path = `${this.routes.movements.replace(/\/movements$/, '')}/${action}`
    const body = input.type === 'TRANSFER'
      ? {
          itemId: Number(input.itemId),
          fromLocationId: Number(input.fromLocationId),
          toLocationId: Number(input.toLocationId),
          quantity: input.quantity,
          referenceId: input.reference,
        }
      : {
          itemId: Number(input.itemId),
          locationId: Number(input.locationId),
          quantity: input.quantity,
          referenceId: input.reference,
        }
    const response = await this.send<unknown>(path, {
      method: 'POST',
      body: JSON.stringify(body),
    })
    return adaptMovement(response)
  }

  async getLocations(query: ListQuery) {
    const page = adaptBackendPage<Record<string, unknown>>(
      await this.send<unknown>(this.listPath(this.routes.locations, query)),
    )
    return {
      ...page,
      items: page.items.map((location) => ({
        id: String(location.id),
        name: String(location.name ?? ''),
        type: String(location.type ?? ''),
        itemCount: 0,
        totalUnits: 0,
      })),
    }
  }

  getLocation(id: string) {
    return this.send<unknown>(this.routes.location(id)).then(async (location) => {
      const levels = await this.send<StockLevelResponse[]>(`${this.routes.location(id)}/stock`)
      return adaptLocationDetail(location, levels)
    })
  }

  async getLoans(query: ListQuery) {
    const page = adaptBackendPage<unknown>(await this.send<unknown>(this.listPath(this.routes.loans, query)))
    return { ...page, items: page.items.map(adaptLoan) }
  }

  async createLoan(input: LoanInput) {
    const dueAt = input.dueAt.includes('T')
      ? input.dueAt
      : `${input.dueAt}T23:59:59Z`
    const response = await this.send<unknown>(this.routes.loans, {
      method: 'POST',
      body: JSON.stringify({
        itemId: Number(input.itemId),
        borrowerUserId: input.borrowerUserId ? Number(input.borrowerUserId) : undefined,
        eventId: input.eventId ? Number(input.eventId) : undefined,
        issuedFromLocationId: Number(input.issuedFromLocationId),
        quantity: input.quantity,
        dueAt,
      }),
    })
    return adaptLoan(response)
  }

  checkInLoan(id: string) {
    return this.send<unknown>(this.routes.loanCheckIn(id), {
      method: 'POST',
      body: JSON.stringify({}),
    }).then(adaptLoan)
  }

  async getEvents(query: ListQuery) {
    const page = adaptBackendPage<unknown>(await this.send<unknown>(this.listPath(this.routes.events, query)))
    return { ...page, items: page.items.map(adaptEvent) }
  }

  async getEvent(id: string) {
    const response = await this.send<Record<string, unknown>>(this.routes.event(id))
    const event = adaptEvent(response.event)
    const equipment = Array.isArray(response.equipment) ? response.equipment : []
    return {
      ...event,
      equipmentCount: equipment.length,
      equipmentPlan: equipment.map((entry) => {
        const row = entry as Record<string, unknown>
        return {
          itemId: String(row.itemId ?? ''),
          itemName: String(row.itemName ?? ''),
          quantity: Number(row.plannedQuantity ?? 0),
          availableQuantity: Math.max(0, Number(row.plannedQuantity ?? 0) - Number(row.issuedQuantity ?? 0)),
        }
      }),
    } satisfies EventDetail
  }

  async getClaims(query: ListQuery) {
    const backendQuery = {
      ...query,
      status: query.status === 'PENDING' ? 'REQUESTED' : query.status,
    }
    const page = adaptBackendPage<unknown>(
      await this.send<unknown>(this.listPath(this.routes.claims, backendQuery)),
    )
    return { ...page, items: page.items.map(adaptClaim) }
  }

  decideClaim(id: string, decision: 'approve' | 'reject' | 'pay', input: ClaimDecision) {
    const path = decision === 'approve'
      ? this.routes.claimApprove(id)
      : decision === 'reject'
        ? this.routes.claimReject(id)
        : this.routes.claimMarkPaid(id)
    const body = decision === 'approve' ? undefined
      : decision === 'reject' ? { reason: input.note ?? '' }
        : { paymentReference: input.paymentReference ?? '' }
    return this.send<unknown>(path, {
      method: 'PUT',
      body: body === undefined ? undefined : JSON.stringify(body),
    }).then(adaptClaim)
  }

  async getUsers(query: ListQuery) {
    const page = adaptBackendPage<unknown>(await this.send<unknown>(this.listPath(this.routes.users, query)))
    return { ...page, items: page.items.map(adaptUser) }
  }

  async saveUser(input: UserInput) {
    return adaptUser(await this.send<unknown>(this.routes.users, {
      method: 'POST',
      body: JSON.stringify(input),
    }))
  }

  async getAudit(query: ListQuery) {
    const page = adaptBackendPage<Record<string, unknown>>(
      await this.send<unknown>(this.listPath(this.routes.audit, query)),
    )
    return {
      ...page,
      items: page.items.map((row) => ({
        id: String(row.id ?? ''),
        actor: String(row.actorId ?? ''),
        action: String(row.action ?? ''),
        target: `${String(row.entityType ?? '')} ${String(row.entityId ?? '')}`.trim(),
        createdAt: String(row.createdAt ?? ''),
      })),
    }
  }

  async getReportCsv() {
    const response = await this.request(`${this.routes.report}?format=csv`, { headers: { Accept: 'text/csv' } })
    return response.blob()
  }
}

export const api = new HttpInventoryApi()
