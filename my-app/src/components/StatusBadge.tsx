import { Badge } from 'steamlabsui'
import type { RecordStatus } from '../api/types'

const variants: Record<RecordStatus, 'primary' | 'secondary' | 'destructive' | 'outline' | 'neutral'> = {
  ACTIVE: 'secondary',
  ARCHIVED: 'neutral',
  LOW_STOCK: 'primary',
  OVERDUE: 'destructive',
  PENDING: 'primary',
  APPROVED: 'secondary',
  REJECTED: 'destructive',
  PAID: 'secondary',
  COMPLETED: 'secondary',
}

export function StatusBadge({ status }: { status: RecordStatus | string }) {
  const variant = Object.hasOwn(variants, status) ? variants[status as RecordStatus] : 'outline'
  return <Badge variant={variant} dot>{status.replaceAll('_', ' ').toLowerCase()}</Badge>
}
