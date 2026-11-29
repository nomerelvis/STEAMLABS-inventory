export type Role = 'ADMIN' | 'STORE_KEEPER' | 'EVENTS_OFFICER' | 'INSTRUCTOR'

export interface User {
  id: string
  name: string
  email: string
  role: Role
}

export interface Session {
  accessToken: string
  user: User
}

export type RecordStatus =
  | 'ACTIVE'
  | 'ARCHIVED'
  | 'LOW_STOCK'
  | 'OVERDUE'
  | 'PENDING'
  | 'APPROVED'
  | 'REJECTED'
  | 'PAID'
  | 'COMPLETED'

export interface InventoryItem {
  id: string
  name: string
  sku: string
  category: string
  unit: string
  quantity: number
  reorderLevel: number
  locationName: string
  status: RecordStatus
}

export interface StockMovement {
  id: string
  itemName: string
  type: 'RECEIVE' | 'ISSUE' | 'RETURN' | 'ADJUST' | 'TRANSFER'
  quantity: number
  fromLocation?: string
  toLocation?: string
  reference: string
  createdAt: string
}

export interface Location {
  id: string
  name: string
  type: string
  itemCount: number
  totalUnits: number
}

export interface LocationDetail {
  location: Location
  items: InventoryItem[]
}

export interface StockLevelResponse {
  itemId: number
  itemName: string
  sku: string
  locationId: number
  locationName: string
  quantity: number
  reorderLevel: number
}

export interface Loan {
  id: string
  itemName: string
  borrower: string
  eventName?: string
  quantity: number
  dueDate: string
  status: 'ACTIVE' | 'OVERDUE' | 'RETURNED'
}

export interface EventRecord {
  id: string
  name: string
  location: string
  startDate: string
  endDate: string
  status: 'UPCOMING' | 'IN_PROGRESS' | 'COMPLETED'
  equipmentCount: number
}

export interface EventDetail extends EventRecord {
  equipmentPlan: Array<{
    itemId: string
    itemName: string
    quantity: number
    availableQuantity: number
  }>
}

export interface ReimbursementClaim {
  id: string
  eventName: string
  claimant: string
  category: string
  amount: number
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'PAID'
  paymentReference?: string
  submittedAt: string
}

export interface AuditEntry {
  id: string
  actor: string
  action: string
  target: string
  createdAt: string
}

export interface DashboardSummary {
  itemCount: number
  lowStockCount: number
  overdueLoanCount: number
  upcomingEventCount: number
  claimsAwaitingApproval: number
  recentMovements: StockMovement[]
  recentAlerts: Array<{ id: string; subject: string; message: string; createdAt: string }>
}

export interface Page<T> {
  items: T[]
  page: number
  pageSize: number
  totalItems: number
}

export interface ListQuery {
  page: number
  pageSize: number
  search?: string
  status?: string
}

export interface ItemInput {
  name: string
  sku: string
  category: string
  type?: 'CONSUMABLE' | 'DURABLE'
  unit: string
  reorderLevel: number
}

export interface MovementInput {
  itemId: string
  type: StockMovement['type']
  quantity: number
  locationId?: string
  fromLocationId?: string
  toLocationId?: string
  reference: string
}

export interface LoanInput {
  itemId: string
  borrowerUserId?: string
  eventId?: string
  issuedFromLocationId: string
  quantity: number
  dueAt: string
}

export interface ClaimDecision {
  paymentReference?: string
  note?: string
}

export interface UserInput {
  username: string
  email: string
  password: string
  fullName: string
  role: Role
}

export interface ApiRoutes {
  login: string
  refresh: string
  logout: string
  dashboard: string
  items: string
  item: (id: string) => string
  itemArchive: (id: string) => string
  categories: string
  movements: string
  stockLevels: string
  locations: string
  location: (id: string) => string
  loans: string
  loanCheckIn: (id: string) => string
  events: string
  event: (id: string) => string
  claims: string
  claimApprove: (id: string) => string
  claimReject: (id: string) => string
  claimMarkPaid: (id: string) => string
  users: string
  audit: string
  report: string
}

export interface InventoryApi {
  login(username: string, password: string): Promise<Session>
  refresh(): Promise<Session>
  logout(): Promise<void>
  getDashboard(): Promise<DashboardSummary>
  getItems(query: ListQuery): Promise<Page<InventoryItem>>
  getItem(id: string): Promise<InventoryItem>
  saveItem(input: ItemInput, id?: string): Promise<InventoryItem>
  archiveItem(id: string): Promise<void>
  getMovements(query: ListQuery): Promise<Page<StockMovement>>
  createMovement(input: MovementInput): Promise<StockMovement>
  getLocations(query: ListQuery): Promise<Page<Location>>
  getLocation(id: string): Promise<LocationDetail>
  getLoans(query: ListQuery): Promise<Page<Loan>>
  createLoan(input: LoanInput): Promise<Loan>
  checkInLoan(id: string): Promise<Loan>
  getEvents(query: ListQuery): Promise<Page<EventRecord>>
  getEvent(id: string): Promise<EventDetail>
  getClaims(query: ListQuery): Promise<Page<ReimbursementClaim>>
  decideClaim(
    id: string,
    decision: 'approve' | 'reject' | 'pay',
    input: ClaimDecision,
  ): Promise<ReimbursementClaim>
  getUsers(query: ListQuery): Promise<Page<User>>
  saveUser(input: UserInput): Promise<User>
  getAudit(query: ListQuery): Promise<Page<AuditEntry>>
  getReportCsv(): Promise<Blob>
}

export function adaptPage<T>(payload: unknown): Page<T> {
  if (typeof payload !== 'object' || payload === null) {
    throw new Error('The server returned a collection in an unsupported format.')
  }
  const record = payload as Record<string, unknown>
  if (
    !Array.isArray(record.items)
    || typeof record.page !== 'number'
    || typeof record.pageSize !== 'number'
    || typeof record.totalItems !== 'number'
  ) throw new Error('The server returned a collection in an unsupported format.')
  return {
    items: record.items as T[],
    page: record.page,
    pageSize: record.pageSize,
    totalItems: record.totalItems,
  }
}
