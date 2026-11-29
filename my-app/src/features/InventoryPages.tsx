import { useState, type ReactNode } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import {
  Alert,
  Button,
  Card,
  Dialog,
  EmptyState,
  Field,
  Input,
  PageHeader,
  Pagination,
  Select,
  Skeleton,
  Stat,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  useToast,
} from 'steamlabsui'
import { api } from '../api/client'
import { useAuth } from '../auth/AuthProvider'
import type {
  AuditEntry,
  DashboardSummary,
  EventRecord,
  InventoryItem,
  ItemInput,
  ListQuery,
  Loan,
  LoanInput,
  Location,
  LocationDetail,
  EventDetail,
  MovementInput,
  Page,
  ReimbursementClaim,
  StockMovement,
  User,
  UserInput,
} from '../api/types'
import { StatusBadge } from '../components/StatusBadge'

type PageName = 'dashboard' | 'items' | 'item-detail' | 'stock' | 'locations' | 'location-detail' | 'loans' | 'events' | 'event-detail' | 'claims' | 'reports' | 'admin'
type Column<T> = { title: string; render: (row: T) => ReactNode }
type Identified = { id: string }

const pageSize = 10

function usePagedData<T>(
  key: string,
  load: (query: ListQuery) => Promise<Page<T>>,
) {
  const [page, setPage] = useState(1)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const query = useQuery({
    queryKey: [key, page, search, status],
    queryFn: () => load({ page, pageSize, search, status: status || undefined }),
  })
  return { ...query, page, setPage, search, setSearch, status, setStatus }
}

type PagedData<T> = ReturnType<typeof usePagedData<T>>

function DataTable<T extends Identified>({
  rows,
  columns,
  loading,
  error,
  onRetry,
  emptyTitle,
}: {
  rows?: T[]
  columns: Column<T>[]
  loading: boolean
  error: Error | null
  onRetry: () => void
  emptyTitle: string
}) {
  if (loading) {
    return <div className="loading-lines" aria-label="Loading records">
      <Skeleton height={46} /><Skeleton height={46} /><Skeleton height={46} />
    </div>
  }
  if (error) {
    return <Alert tone="danger" title="Could not load records" action={<Button variant="outline" onClick={onRetry}>Try again</Button>}>
      {error.message}
    </Alert>
  }
  if (!rows?.length) {
    return <EmptyState title={emptyTitle} description="Try changing your search or filters, or add a new record." />
  }
  return (
    <div className="table-scroll">
      <Table>
        <TableHeader>
          <TableRow>{columns.map((column) => <TableHead key={column.title}>{column.title}</TableHead>)}</TableRow>
        </TableHeader>
        <TableBody>
          {rows.map((row) => (
            <TableRow key={row.id}>
              {columns.map((column) => <TableCell key={column.title}>{column.render(row)}</TableCell>)}
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  )
}

function DataPage<T extends Identified>({
  title,
  description,
  data,
  columns,
  emptyTitle,
  action,
  statusOptions,
}: {
  title: string
  description: string
  data: PagedData<T>
  columns: Column<T>[]
  emptyTitle: string
  action?: ReactNode
  statusOptions?: string[]
}) {
  const pageCount = Math.max(1, Math.ceil((data.data?.totalItems ?? 0) / (data.data?.pageSize ?? pageSize)))
  return (
    <>
      <PageHeader title={title} description={description} actions={action} />
      <Card className="data-card">
        <div className="table-toolbar">
          <Field label={`Search ${title.toLowerCase()}`} className="search-field">
            <Input value={data.search} onChange={(event) => {
              data.setSearch(event.target.value)
              data.setPage(1)
            }} placeholder="Search..." />
          </Field>
          {statusOptions && (
            <Field label="Status" className="filter-field">
              <Select value={data.status} onChange={(event) => {
                data.setStatus(event.target.value)
                data.setPage(1)
              }}>
                <option value="">All statuses</option>
                {statusOptions.map((option) => <option key={option} value={option}>{option.replaceAll('_', ' ')}</option>)}
              </Select>
            </Field>
          )}
        </div>
        <DataTable
          rows={data.data?.items}
          columns={columns}
          loading={data.isPending}
          error={data.error}
          onRetry={() => void data.refetch()}
          emptyTitle={emptyTitle}
        />
        {data.data && data.data.totalItems > 0 && (
          <div className="table-pagination">
            <span>{data.data.totalItems} records</span>
            <Pagination page={data.page} pageCount={pageCount} onPageChange={data.setPage} />
          </div>
        )}
      </Card>
    </>
  )
}

function useNotices() {
  const { toast } = useToast()
  return {
    success: (title: string) => toast({ title, tone: 'success' }),
    failure: (error: unknown) => toast({
      title: 'Action failed',
      description: error instanceof Error ? error.message : 'Please try again.',
      tone: 'danger',
    }),
  }
}

const itemSchema = z.object({
  name: z.string().trim().min(2, 'Enter an item name.'),
  sku: z.string().trim().min(1, 'Enter an item code.'),
  category: z.string().trim().min(1, 'Choose a category.'),
  type: z.enum(['CONSUMABLE', 'DURABLE']),
  unit: z.string().trim().min(1, 'Enter a unit.'),
  reorderLevel: z.coerce.number().int().min(0, 'Reorder level cannot be negative.'),
})

function ItemDialog({ close, item }: { close: () => void; item?: InventoryItem }) {
  const queryClient = useQueryClient()
  const notices = useNotices()
  const form = useForm<z.input<typeof itemSchema>, unknown, ItemInput>({
    resolver: zodResolver(itemSchema),
    defaultValues: item
      ? { name: item.name, sku: item.sku, category: item.category, type: 'CONSUMABLE', unit: item.unit, reorderLevel: item.reorderLevel }
      : { name: '', sku: '', category: '', type: 'CONSUMABLE', unit: 'each', reorderLevel: 0 },
  })
  const mutation = useMutation({
    mutationFn: (input: ItemInput) => api.saveItem(input, item?.id),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['items'] })
      notices.success(item ? 'Item updated' : 'Item created')
      close()
    },
    onError: notices.failure,
  })
  return (
    <Dialog
      open
      onClose={close}
      title="Add an inventory item"
      description="Create the item record first; stock quantities are changed through movements."
      side="right"
      footer={<><Button variant="outline" onClick={close}>Cancel</Button><Button type="submit" form="item-form" loading={mutation.isPending}>Save item</Button></>}
    >
      <form id="item-form" className="form-stack" onSubmit={form.handleSubmit((values) => mutation.mutate(values))} noValidate>
        <Field label="Item name" required error={form.formState.errors.name?.message}><Input {...form.register('name')} /></Field>
        <Field label="Item code" required error={form.formState.errors.sku?.message}><Input {...form.register('sku')} /></Field>
        <Field label="Category" required error={form.formState.errors.category?.message}><Input {...form.register('category')} /></Field>
        <Field label="Item type" required error={form.formState.errors.type?.message}>
          <Select {...form.register('type')}>
            <option value="CONSUMABLE">Consumable</option>
            <option value="DURABLE">Durable</option>
          </Select>
        </Field>
        <Field label="Unit" required error={form.formState.errors.unit?.message}><Input {...form.register('unit')} /></Field>
        <Field label="Reorder level" required error={form.formState.errors.reorderLevel?.message}><Input type="number" min="0" {...form.register('reorderLevel')} /></Field>
      </form>
    </Dialog>
  )
}

function ItemsPage() {
  const { user } = useAuth()
  const [selectedItem, setSelectedItem] = useState<InventoryItem | null>(null)
  const [archiveItem, setArchiveItem] = useState<InventoryItem | null>(null)
  const [createOpen, setCreateOpen] = useState(false)
  const queryClient = useQueryClient()
  const notices = useNotices()
  const canManage = user?.role === 'ADMIN' || user?.role === 'STORE_KEEPER'
  const data = usePagedData<InventoryItem>('items', (query) => api.getItems(query))
  const archive = useMutation({
    mutationFn: (id: string) => api.archiveItem(id),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['items'] })
      notices.success('Item archived')
      setArchiveItem(null)
    },
    onError: notices.failure,
  })
  const columns: Column<InventoryItem>[] = [
    { title: 'Item', render: (item) => <Link className="record-link" to={`/items/${item.id}`}>{item.name}<span>{item.sku}</span></Link> },
    { title: 'Category', render: (item) => item.category },
    { title: 'In stock', render: (item) => `${item.quantity} ${item.unit}` },
    { title: 'Location', render: (item) => item.locationName },
    { title: 'Status', render: (item) => <StatusBadge status={item.status} /> },
    ...(canManage ? [{
      title: 'Actions',
      render: (item: InventoryItem) => item.status !== 'ARCHIVED'
        ? <span className="row-actions">
          <Button variant="outline" size="sm" onClick={() => setSelectedItem(item)}>Edit</Button>
          <Button variant="ghost" size="sm" onClick={() => setArchiveItem(item)}>Archive</Button>
        </span>
        : <span>Archived</span>,
    }] : []),
  ]
  return (
    <>
      <DataPage
        title="Items"
        description="A searchable catalogue of equipment and consumables across your locations."
        data={data}
        columns={columns}
        emptyTitle="No items found"
        statusOptions={['ACTIVE', 'LOW_STOCK', 'ARCHIVED']}
        action={canManage && <Button onClick={() => setCreateOpen(true)}>Add item</Button>}
      />
      {createOpen && <ItemDialog close={() => setCreateOpen(false)} />}
      {selectedItem && <ItemDialog key={selectedItem.id} item={selectedItem} close={() => setSelectedItem(null)} />}
      {archiveItem && (
        <Dialog
          open
          onClose={() => setArchiveItem(null)}
          title={`Archive ${archiveItem.name}?`}
          description="The item will be marked archived and will no longer appear as active inventory."
          footer={<>
            <Button variant="outline" onClick={() => setArchiveItem(null)}>Cancel</Button>
            <Button variant="destructive" onClick={() => archive.mutate(archiveItem.id)} loading={archive.isPending}>Archive item</Button>
          </>}
        />
      )}
    </>
  )
}

function ItemDetailPage() {
  const { id = '' } = useParams()
  const query = useQuery({ queryKey: ['item', id], queryFn: () => api.getItem(id) })
  if (query.isPending) return <Card className="detail-card"><Skeleton height={40} /><Skeleton height={120} /></Card>
  if (query.error) return <Alert tone="danger" title="Could not load item" action={<Button variant="outline" onClick={() => void query.refetch()}>Try again</Button>}>{query.error.message}</Alert>
  const item = query.data
  return (
    <>
      <PageHeader title={item.name} description={`Item code ${item.sku}`} back={<Link to="/items">← Back to items</Link>} />
      <Card className="detail-card">
        <dl className="detail-grid">
          <div><dt>Category</dt><dd>{item.category}</dd></div>
          <div><dt>Available stock</dt><dd>{item.quantity} {item.unit}</dd></div>
          <div><dt>Reorder level</dt><dd>{item.reorderLevel} {item.unit}</dd></div>
          <div><dt>Location</dt><dd>{item.locationName}</dd></div>
          <div><dt>Status</dt><dd><StatusBadge status={item.status} /></dd></div>
        </dl>
        <p className="helper-text">Stock changes must be recorded as movements in the Stock section.</p>
      </Card>
    </>
  )
}

const movementSchema = z.object({
  itemId: z.string().trim().min(1, 'Enter the item ID.'),
  type: z.enum(['RECEIVE', 'ISSUE', 'RETURN', 'TRANSFER']),
  quantity: z.coerce.number().int().positive('Quantity must be greater than zero.'),
  locationId: z.string().optional(),
  fromLocationId: z.string().optional(),
  toLocationId: z.string().optional(),
  reference: z.string().trim().min(1, 'Enter a reference.'),
}).superRefine((movement, context) => {
  if (movement.type !== 'TRANSFER' && !movement.locationId?.trim()) {
    context.addIssue({ code: 'custom', path: ['locationId'], message: 'Enter the stock location ID.' })
  }
  if (movement.type === 'TRANSFER' && !movement.fromLocationId?.trim()) {
    context.addIssue({ code: 'custom', path: ['fromLocationId'], message: 'Enter the source location ID.' })
  }
  if (movement.type === 'TRANSFER' && !movement.toLocationId?.trim()) {
    context.addIssue({ code: 'custom', path: ['toLocationId'], message: 'Enter the destination location ID.' })
  }
})

function MovementDialog({ close }: { close: () => void }) {
  const queryClient = useQueryClient()
  const notices = useNotices()
  const form = useForm<z.input<typeof movementSchema>, unknown, MovementInput>({
    resolver: zodResolver(movementSchema),
    defaultValues: { itemId: '', type: 'RECEIVE', quantity: 1, locationId: '', fromLocationId: '', toLocationId: '', reference: '' },
  })
  const mutation = useMutation({
    mutationFn: (input: MovementInput) => api.createMovement(input),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['movements'] }),
        queryClient.invalidateQueries({ queryKey: ['items'] }),
        queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
      ])
      notices.success('Stock movement recorded')
      close()
    },
    onError: notices.failure,
  })
  return (
    <Dialog open onClose={close} title="Record stock movement" description="Every stock change is recorded as a movement." side="right"
      footer={<><Button variant="outline" onClick={close}>Cancel</Button><Button type="submit" form="movement-form" loading={mutation.isPending}>Record movement</Button></>}>
      <form id="movement-form" className="form-stack" onSubmit={form.handleSubmit((values) => mutation.mutate(values))} noValidate>
        <Field label="Item ID" required hint="Use the item ID supplied by the inventory catalogue." error={form.formState.errors.itemId?.message}><Input {...form.register('itemId')} /></Field>
        <Field label="Movement type" required error={form.formState.errors.type?.message}>
          <Select {...form.register('type')}>
            {['RECEIVE', 'ISSUE', 'RETURN', 'TRANSFER'].map((type) => <option key={type} value={type}>{type}</option>)}
          </Select>
        </Field>
        {form.watch('type') !== 'TRANSFER' && (
          <Field label="Location ID" required error={form.formState.errors.locationId?.message}>
            <Input {...form.register('locationId')} />
          </Field>
        )}
        {form.watch('type') === 'TRANSFER' && <>
          <Field label="Source location ID" required error={form.formState.errors.fromLocationId?.message}><Input {...form.register('fromLocationId')} /></Field>
          <Field label="Destination location ID" required error={form.formState.errors.toLocationId?.message}><Input {...form.register('toLocationId')} /></Field>
        </>}
        <Field label="Quantity" required error={form.formState.errors.quantity?.message}><Input type="number" min="1" {...form.register('quantity')} /></Field>
        <Field label="Reference" required error={form.formState.errors.reference?.message}><Input placeholder="Purchase order or issue note" {...form.register('reference')} /></Field>
      </form>
    </Dialog>
  )
}

function StockPage() {
  const [dialogOpen, setDialogOpen] = useState(false)
  const data = usePagedData<StockMovement>('movements', (query) => api.getMovements(query))
  const columns: Column<StockMovement>[] = [
    { title: 'Date', render: (movement) => dateLabel(movement.createdAt) },
    { title: 'Item', render: (movement) => movement.itemName },
    { title: 'Movement', render: (movement) => movement.type },
    { title: 'Quantity', render: (movement) => movement.quantity },
    { title: 'Reference', render: (movement) => movement.reference },
  ]
  return (
    <>
      <DataPage title="Stock movements" description="Receive, issue, return, adjust or transfer stock with an auditable movement record."
        data={data} columns={columns} emptyTitle="No stock movements" action={<Button onClick={() => setDialogOpen(true)}>Record movement</Button>} />
      {dialogOpen && <MovementDialog close={() => setDialogOpen(false)} />}
    </>
  )
}

function LocationsPage() {
  const data = usePagedData<Location>('locations', (query) => api.getLocations(query))
  const columns: Column<Location>[] = [
    { title: 'Location', render: (location) => <Link className="record-link" to={`/locations/${location.id}`}>{location.name}</Link> },
    { title: 'Type', render: (location) => location.type },
    { title: 'Items', render: (location) => location.itemCount },
    { title: 'Units held', render: (location) => location.totalUnits },
  ]
  return <DataPage title="Locations" description="Browse storage locations and the stock held at each one." data={data} columns={columns} emptyTitle="No locations found" />
}

function LocationDetailPage() {
  const { id = '' } = useParams()
  const query = useQuery({ queryKey: ['location', id], queryFn: () => api.getLocation(id) })
  if (query.isPending) return <Card className="detail-card"><Skeleton height={40} /><Skeleton height={120} /></Card>
  if (query.error) return <Alert tone="danger" title="Could not load location" action={<Button variant="outline" onClick={() => void query.refetch()}>Try again</Button>}>{query.error.message}</Alert>
  const detail: LocationDetail = query.data
  const columns: Column<InventoryItem>[] = [
    { title: 'Item', render: (item) => <Link className="record-link" to={`/items/${item.id}`}>{item.name}<span>{item.sku}</span></Link> },
    { title: 'Category', render: (item) => item.category },
    { title: 'Quantity', render: (item) => `${item.quantity} ${item.unit}` },
    { title: 'Status', render: (item) => <StatusBadge status={item.status} /> },
  ]
  return (
    <>
      <PageHeader title={detail.location.name} description={`${detail.location.type} · ${detail.location.totalUnits} units across ${detail.location.itemCount} items`} back={<Link to="/locations">← Back to locations</Link>} />
      <Card className="data-card">
        <DataTable rows={detail.items} columns={columns} loading={false} error={null} onRetry={() => void query.refetch()} emptyTitle="No stock at this location" />
      </Card>
    </>
  )
}

const loanSchema = z.object({
  itemId: z.string().trim().min(1, 'Enter the item ID.'),
  borrowerUserId: z.string().optional(),
  eventId: z.string().optional(),
  issuedFromLocationId: z.string().trim().min(1, 'Enter the issue location ID.'),
  quantity: z.coerce.number().int().positive('Quantity must be greater than zero.'),
  dueAt: z.string().min(1, 'Select a due date.'),
}).superRefine((loan, context) => {
  if (Boolean(loan.borrowerUserId?.trim()) === Boolean(loan.eventId?.trim())) {
    context.addIssue({
      code: 'custom',
      path: ['borrowerUserId'],
      message: 'Enter exactly one borrower user ID or event ID.',
    })
  }
})

function LoanDialog({ close }: { close: () => void }) {
  const queryClient = useQueryClient()
  const notices = useNotices()
  const form = useForm<z.input<typeof loanSchema>, unknown, LoanInput>({
    resolver: zodResolver(loanSchema),
    defaultValues: { itemId: '', borrowerUserId: '', eventId: '', issuedFromLocationId: '', quantity: 1, dueAt: '' },
  })
  const mutation = useMutation({
    mutationFn: (input: LoanInput) => api.createLoan(input),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['loans'] }),
        queryClient.invalidateQueries({ queryKey: ['items'] }),
      ])
      notices.success('Loan checked out')
      close()
    },
    onError: notices.failure,
  })
  return (
    <Dialog open onClose={close} title="Check out equipment" side="right"
      footer={<><Button variant="outline" onClick={close}>Cancel</Button><Button type="submit" form="loan-form" loading={mutation.isPending}>Check out</Button></>}>
      <form id="loan-form" className="form-stack" onSubmit={form.handleSubmit((values) => mutation.mutate(values))} noValidate>
        <Field label="Item ID" required error={form.formState.errors.itemId?.message}><Input {...form.register('itemId')} /></Field>
        <Field label="Borrower user ID" hint="Enter this or an event ID, but not both." error={form.formState.errors.borrowerUserId?.message}><Input {...form.register('borrowerUserId')} /></Field>
        <Field label="Event ID" hint="Enter this or a borrower user ID, but not both."><Input {...form.register('eventId')} /></Field>
        <Field label="Issue location ID" required error={form.formState.errors.issuedFromLocationId?.message}><Input {...form.register('issuedFromLocationId')} /></Field>
        <Field label="Quantity" required error={form.formState.errors.quantity?.message}><Input type="number" min="1" {...form.register('quantity')} /></Field>
        <Field label="Due date" required error={form.formState.errors.dueAt?.message}><Input type="date" {...form.register('dueAt')} /></Field>
      </form>
    </Dialog>
  )
}

function LoansPage() {
  const { user } = useAuth()
  const canManage = user?.role === 'ADMIN' || user?.role === 'STORE_KEEPER'
  const [dialogOpen, setDialogOpen] = useState(false)
  const queryClient = useQueryClient()
  const notices = useNotices()
  const data = usePagedData<Loan>('loans', (query) => api.getLoans(query))
  const checkIn = useMutation({
    mutationFn: (id: string) => api.checkInLoan(id),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['loans'] }),
        queryClient.invalidateQueries({ queryKey: ['items'] }),
      ])
      notices.success('Loan checked in')
    },
    onError: notices.failure,
  })
  const columns: Column<Loan>[] = [
    { title: 'Equipment', render: (loan) => loan.itemName },
    { title: 'Borrower', render: (loan) => loan.borrower },
    { title: 'Event', render: (loan) => loan.eventName ?? 'Staff loan' },
    { title: 'Quantity', render: (loan) => loan.quantity },
    { title: 'Due date', render: (loan) => dateLabel(loan.dueDate) },
    { title: 'Status', render: (loan) => <StatusBadge status={loan.status === 'RETURNED' ? 'COMPLETED' : loan.status} /> },
    ...(canManage ? [{ title: 'Action', render: (loan: Loan) => loan.status !== 'RETURNED'
      ? <Button variant="outline" size="sm" onClick={() => checkIn.mutate(loan.id)} loading={checkIn.isPending}>Check in</Button>
      : <span>Returned</span> }] : []),
  ]
  return (
    <>
      <DataPage title="Loans" description="Track equipment checked out to staff and events, including overdue returns."
        data={data} columns={columns} emptyTitle="No equipment loans" statusOptions={['ACTIVE', 'OVERDUE', 'RETURNED']}
        action={canManage && <Button onClick={() => setDialogOpen(true)}>Check out equipment</Button>} />
      {dialogOpen && <LoanDialog close={() => setDialogOpen(false)} />}
    </>
  )
}

function EventsPage() {
  const data = usePagedData<EventRecord>('events', (query) => api.getEvents(query))
  const columns: Column<EventRecord>[] = [
    { title: 'Event', render: (event) => <Link className="record-link" to={`/events/${event.id}`}>{event.name}</Link> },
    { title: 'Location', render: (event) => event.location },
    { title: 'Dates', render: (event) => `${dateLabel(event.startDate)} – ${dateLabel(event.endDate)}` },
    { title: 'Equipment planned', render: (event) => event.equipmentCount },
    { title: 'Status', render: (event) => <StatusBadge status={event.status} /> },
  ]
  return <DataPage title="Events" description="See upcoming programs and the equipment planned for each event." data={data} columns={columns} emptyTitle="No events found" statusOptions={['UPCOMING', 'IN_PROGRESS', 'COMPLETED']} />
}

function EventDetailPage() {
  const { id = '' } = useParams()
  const query = useQuery({ queryKey: ['event', id], queryFn: () => api.getEvent(id) })
  if (query.isPending) return <Card className="detail-card"><Skeleton height={40} /><Skeleton height={120} /></Card>
  if (query.error) return <Alert tone="danger" title="Could not load event" action={<Button variant="outline" onClick={() => void query.refetch()}>Try again</Button>}>{query.error.message}</Alert>
  const event: EventDetail = query.data
  return (
    <>
      <PageHeader title={event.name} description={`${event.location} · ${dateLabel(event.startDate)} – ${dateLabel(event.endDate)}`} back={<Link to="/events">← Back to events</Link>} meta={<StatusBadge status={event.status} />} />
      <Card className="data-card">
        <h2 className="table-section-heading">Equipment plan</h2>
        {event.equipmentPlan.length ? <div className="table-scroll">
          <Table>
            <TableHeader><TableRow><TableHead>Equipment</TableHead><TableHead>Planned</TableHead><TableHead>Available</TableHead></TableRow></TableHeader>
            <TableBody>{event.equipmentPlan.map((entry) => <TableRow key={entry.itemId}>
              <TableCell><Link className="record-link" to={`/items/${entry.itemId}`}>{entry.itemName}</Link></TableCell>
              <TableCell>{entry.quantity}</TableCell><TableCell>{entry.availableQuantity}</TableCell>
            </TableRow>)}</TableBody>
          </Table>
        </div> : <EmptyState title="No equipment planned" description="No inventory has been assigned to this event." />}
      </Card>
    </>
  )
}

const paymentSchema = z.object({
  paymentReference: z.string().trim().min(1, 'Enter a payment reference.'),
})

function ClaimPaidDialog({ claim, close }: { claim: ReimbursementClaim; close: () => void }) {
  const queryClient = useQueryClient()
  const notices = useNotices()
  const form = useForm<z.input<typeof paymentSchema>, unknown, { paymentReference: string }>({
    resolver: zodResolver(paymentSchema),
    defaultValues: { paymentReference: '' },
  })
  const mutation = useMutation({
    mutationFn: (input: { paymentReference: string }) => api.decideClaim(claim.id, 'pay', input),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['claims'] })
      notices.success('Claim marked paid')
      close()
    },
    onError: notices.failure,
  })
  return (
    <Dialog open onClose={close} title="Mark claim as paid" description={`${claim.eventName} · ${formatMoney(claim.amount)}`}
      footer={<><Button variant="outline" onClick={close}>Cancel</Button><Button type="submit" form="claim-payment-form" loading={mutation.isPending}>Confirm payment</Button></>}>
      <form id="claim-payment-form" className="form-stack" onSubmit={form.handleSubmit((values) => mutation.mutate(values))} noValidate>
        <Field label="Payment reference" required hint="Enter the transaction reference only. Do not enter bank or mobile money account details." error={form.formState.errors.paymentReference?.message}>
          <Input {...form.register('paymentReference')} />
        </Field>
      </form>
    </Dialog>
  )
}

function ClaimsPage() {
  const queryClient = useQueryClient()
  const notices = useNotices()
  const [paymentClaim, setPaymentClaim] = useState<ReimbursementClaim | null>(null)
  const data = usePagedData<ReimbursementClaim>('claims', (query) => api.getClaims(query))
  const mutation = useMutation({
    mutationFn: ({ id, action }: { id: string; action: 'approve' | 'reject' | 'pay' }) => api.decideClaim(id, action, {}),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['claims'] })
      notices.success('Claim status updated')
    },
    onError: notices.failure,
  })
  const columns: Column<ReimbursementClaim>[] = [
    { title: 'Event', render: (claim) => claim.eventName },
    { title: 'Claimant', render: (claim) => claim.claimant },
    { title: 'Category', render: (claim) => claim.category },
    { title: 'Amount', render: (claim) => formatMoney(claim.amount) },
    { title: 'Status', render: (claim) => <StatusBadge status={claim.status} /> },
    { title: 'Payment reference', render: (claim) => claim.paymentReference || '—' },
    { title: 'Actions', render: (claim) => claim.status === 'PENDING'
      ? <span className="row-actions">
        <Button size="sm" onClick={() => mutation.mutate({ id: claim.id, action: 'approve' })} loading={mutation.isPending}>Approve</Button>
        <Button size="sm" variant="outline" onClick={() => mutation.mutate({ id: claim.id, action: 'reject' })} loading={mutation.isPending}>Reject</Button>
      </span>
      : claim.status === 'APPROVED'
        ? <Button size="sm" variant="outline" onClick={() => setPaymentClaim(claim)}>Mark paid</Button>
        : <span>—</span> },
  ]
  return <>
    <DataPage title="Reimbursements" description="Review event claims. Only amounts, categories, statuses and payment references are collected here."
      data={data} columns={columns} emptyTitle="No reimbursement claims" statusOptions={['PENDING', 'APPROVED', 'REJECTED', 'PAID']} />
    {paymentClaim && <ClaimPaidDialog claim={paymentClaim} close={() => setPaymentClaim(null)} />}
  </>
}

function DashboardPage() {
  const query = useQuery<DashboardSummary>({ queryKey: ['dashboard'], queryFn: () => api.getDashboard() })
  return (
    <>
      <PageHeader title="Good day" description="Here is the latest view of equipment and activity across STEAMLabs Africa." />
      {query.isPending ? (
        <div className="stats-grid" aria-label="Loading dashboard">
          {Array.from({ length: 5 }, (_, index) => <Skeleton key={index} height={138} />)}
        </div>
      ) : query.error ? (
        <Alert tone="danger" title="Dashboard data unavailable" action={<Button variant="outline" onClick={() => void query.refetch()}>Try again</Button>}>
          {query.error.message}
        </Alert>
      ) : (
        <>
          <section className="stats-grid" aria-label="Inventory summary">
            <Stat variant="tile" label="Items in catalogue" value={query.data.itemCount} />
            <Stat variant="tile" label="Low stock" value={query.data.lowStockCount} />
            <Stat variant="tile" label="Overdue loans" value={query.data.overdueLoanCount} />
            <Stat variant="tile" label="Upcoming events" value={query.data.upcomingEventCount} />
            <Stat variant="tile" label="Claims awaiting approval" value={query.data.claimsAwaitingApproval} />
          </section>
          <Card className="dashboard-recent">
            <div className="section-title-row"><div><h2>Recent stock activity</h2><p>Latest recorded changes in stock.</p></div><Link to="/stock">View all movements</Link></div>
            <DataTable
              rows={query.data.recentMovements}
              columns={[
                { title: 'Date', render: (movement) => dateLabel(movement.createdAt) },
                { title: 'Item', render: (movement) => movement.itemName },
                { title: 'Movement', render: (movement) => movement.type },
                { title: 'Quantity', render: (movement) => movement.quantity },
                { title: 'Reference', render: (movement) => movement.reference },
              ]}
              loading={false}
              error={null}
              onRetry={() => void query.refetch()}
              emptyTitle="No recent stock activity"
            />
          </Card>
          <Card className="dashboard-recent">
            <div className="section-title-row"><div><h2>Recent alerts</h2><p>Latest inventory alerts recorded by the application.</p></div></div>
            {query.data.recentAlerts.length === 0
              ? <p>No alerts recorded.</p>
              : <ul>{query.data.recentAlerts.map((alert) => (
                <li key={alert.id}><strong>{alert.subject}</strong> — {alert.message}</li>
              ))}</ul>}
          </Card>
        </>
      )}
    </>
  )
}

function ReportsPage() {
  const query = useQuery({ queryKey: ['dashboard'], queryFn: () => api.getDashboard() })
  const notices = useNotices()
  async function downloadCsv() {
    try {
      const file = await api.getReportCsv()
      const link = document.createElement('a')
      link.href = URL.createObjectURL(file)
      link.download = 'steamlabs-inventory-report.csv'
      link.click()
      URL.revokeObjectURL(link.href)
    } catch (error) {
      notices.failure(error)
    }
  }
  return (
    <>
      <PageHeader title="Reports" description="Review inventory health and export a CSV report." actions={<Button onClick={() => void downloadCsv()}>Export CSV</Button>} />
      {query.isPending ? <div className="stats-grid">{Array.from({ length: 5 }, (_, index) => <Skeleton key={index} height={138} />)}</div>
        : query.error ? <Alert tone="danger" title="Report summary unavailable" action={<Button variant="outline" onClick={() => void query.refetch()}>Try again</Button>}>{query.error.message}</Alert>
          : <div className="stats-grid">
            <Stat variant="tile" label="Items in catalogue" value={query.data.itemCount} />
            <Stat variant="tile" label="Low stock" value={query.data.lowStockCount} />
            <Stat variant="tile" label="Overdue loans" value={query.data.overdueLoanCount} />
            <Stat variant="tile" label="Upcoming events" value={query.data.upcomingEventCount} />
            <Stat variant="tile" label="Claims awaiting approval" value={query.data.claimsAwaitingApproval} />
          </div>}
      <Card className="report-card"><h2>Inventory export</h2><p>Download a CSV snapshot for reconciliation and reporting.</p><Button variant="outline" onClick={() => void downloadCsv()}>Download inventory CSV</Button></Card>
    </>
  )
}

const userSchema = z.object({
  username: z.string().trim().min(1, 'Enter a username.'),
  email: z.string().trim().email('Enter a valid email address.'),
  password: z.string().min(8, 'Use at least 8 characters.').regex(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).+$/, 'Include uppercase, lowercase, and a digit.'),
  fullName: z.string().trim().min(2, 'Enter the user full name.'),
  role: z.enum(['ADMIN', 'STORE_KEEPER', 'EVENTS_OFFICER', 'INSTRUCTOR']),
})

function UserDialog({ close }: { close: () => void }) {
  const queryClient = useQueryClient()
  const notices = useNotices()
  const form = useForm<z.input<typeof userSchema>, unknown, UserInput>({
    resolver: zodResolver(userSchema),
    defaultValues: { username: '', email: '', password: '', fullName: '', role: 'INSTRUCTOR' },
  })
  const mutation = useMutation({
    mutationFn: (input: UserInput) => api.saveUser(input),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['users'] })
      notices.success('User added')
      close()
    },
    onError: notices.failure,
  })
  return (
    <Dialog open onClose={close} title="Add a user" description="Create an account with the appropriate inventory role."
      side="right" footer={<><Button variant="outline" onClick={close}>Cancel</Button><Button type="submit" form="user-form" loading={mutation.isPending}>Add user</Button></>}>
      <form id="user-form" className="form-stack" onSubmit={form.handleSubmit((values) => mutation.mutate(values))} noValidate>
        <Field label="Username" required error={form.formState.errors.username?.message}><Input {...form.register('username')} /></Field>
        <Field label="Work email" required error={form.formState.errors.email?.message}><Input type="email" {...form.register('email')} /></Field>
        <Field label="Temporary password" required error={form.formState.errors.password?.message}><Input type="password" autoComplete="new-password" {...form.register('password')} /></Field>
        <Field label="Full name" required error={form.formState.errors.fullName?.message}><Input {...form.register('fullName')} /></Field>
        <Field label="Role" required error={form.formState.errors.role?.message}>
          <Select {...form.register('role')}>
            <option value="ADMIN">Admin</option>
            <option value="STORE_KEEPER">Store Keeper</option>
            <option value="EVENTS_OFFICER">Events Officer</option>
            <option value="INSTRUCTOR">Instructor</option>
          </Select>
        </Field>
      </form>
    </Dialog>
  )
}

function AdminPage() {
  const [tab, setTab] = useState<'users' | 'audit'>('users')
  const [userDialogOpen, setUserDialogOpen] = useState(false)
  const users = usePagedData<User>('users', (query) => api.getUsers(query))
  const audit = usePagedData<AuditEntry>('audit', (query) => api.getAudit(query))
  const userColumns: Column<User>[] = [
    { title: 'Name', render: (user) => user.name },
    { title: 'Email', render: (user) => user.email },
    { title: 'Role', render: (user) => user.role.replaceAll('_', ' ').toLowerCase() },
    { title: 'Status', render: () => <StatusBadge status="ACTIVE" /> },
  ]
  const auditColumns: Column<AuditEntry>[] = [
    { title: 'Date', render: (entry) => dateLabel(entry.createdAt) },
    { title: 'Actor', render: (entry) => entry.actor },
    { title: 'Action', render: (entry) => entry.action },
    { title: 'Target', render: (entry) => entry.target },
  ]
  return (
    <>
      <PageHeader title="Administration" description="Manage access and review system activity." />
      <div className="tabs-row" role="tablist" aria-label="Administration sections">
        <Button role="tab" aria-selected={tab === 'users'} variant={tab === 'users' ? 'primary' : 'outline'} onClick={() => setTab('users')}>Users & roles</Button>
        <Button role="tab" aria-selected={tab === 'audit'} variant={tab === 'audit' ? 'primary' : 'outline'} onClick={() => setTab('audit')}>Audit log</Button>
      </div>
      {tab === 'users'
        ? <DataPage title="Users & roles" description="Accounts with access to the inventory system." data={users} columns={userColumns} emptyTitle="No users found" action={<Button onClick={() => setUserDialogOpen(true)}>Add user</Button>} />
        : <DataPage title="Audit log" description="Traceable history of important inventory and access changes." data={audit} columns={auditColumns} emptyTitle="No audit entries found" />}
      {userDialogOpen && <UserDialog close={() => setUserDialogOpen(false)} />}
    </>
  )
}

export function InventoryPages({ page }: { page: PageName }) {
  switch (page) {
    case 'dashboard': return <DashboardPage />
    case 'items': return <ItemsPage />
    case 'item-detail': return <ItemDetailPage />
    case 'stock': return <StockPage />
    case 'locations': return <LocationsPage />
    case 'location-detail': return <LocationDetailPage />
    case 'loans': return <LoansPage />
    case 'events': return <EventsPage />
    case 'event-detail': return <EventDetailPage />
    case 'claims': return <ClaimsPage />
    case 'reports': return <ReportsPage />
    case 'admin': return <AdminPage />
  }
}

function dateLabel(value: string) {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('en-KE', { day: 'numeric', month: 'short', year: 'numeric' })
}

function formatMoney(value: number) {
  return new Intl.NumberFormat('en-KE', { style: 'currency', currency: 'KES', maximumFractionDigits: 2 }).format(value)
}
