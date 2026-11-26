import { expect, test } from '@playwright/test'
import type { InventoryItem, Loan, StockMovement } from '../src/api/types'

const user = {
  id: 'user-1',
  name: 'Alex Admin',
  email: 'alex@example.org',
  role: 'ADMIN',
}

test('signs in, creates an item, records stock, and checks out a loan', async ({ page }) => {
  test.setTimeout(60_000)
  const items: InventoryItem[] = []
  const movements: StockMovement[] = []
  const loans: Loan[] = []

  await page.route('**/api/v1/**', async (route) => {
    const request = route.request()
    const url = new URL(request.url())
    const method = request.method()
    const body = method === 'POST' || method === 'PUT' ? request.postDataJSON() as Record<string, unknown> : {}

    if (url.pathname === '/api/v1/auth/refresh' && method === 'POST') {
      await route.fulfill({ json: { accessToken: 'test-token', user } })
      return
    }
    if (url.pathname === '/api/v1/auth/login' && method === 'POST') {
      await route.fulfill({ json: { accessToken: 'test-token', user } })
      return
    }
    if (url.pathname === '/api/v1/auth/logout' && method === 'POST') {
      await route.fulfill({ status: 204 })
      return
    }
    if (url.pathname === '/api/v1/dashboard' && method === 'GET') {
      await route.fulfill({
        json: {
          itemCount: items.length,
          lowStockCount: 0,
          overdueLoanCount: 0,
          upcomingEventCount: 0,
          claimsAwaitingApproval: 0,
          recentMovements: movements,
        },
      })
      return
    }
    if (url.pathname === '/api/v1/items' && method === 'GET') {
      await route.fulfill({ json: { items, page: 1, pageSize: 10, totalItems: items.length } })
      return
    }
    if (url.pathname === '/api/v1/items' && method === 'POST') {
      const item: InventoryItem = {
        id: 'item-1',
        name: String(body.name),
        sku: String(body.sku),
        category: String(body.category),
        unit: String(body.unit),
        quantity: 0,
        reorderLevel: Number(body.reorderLevel),
        locationName: 'Main store',
        status: 'ACTIVE',
      }
      items.push(item)
      await route.fulfill({ json: item })
      return
    }
    if (url.pathname === '/api/v1/stock/movements' && method === 'GET') {
      await route.fulfill({ json: { items: movements, page: 1, pageSize: 10, totalItems: movements.length } })
      return
    }
    if (url.pathname === '/api/v1/stock/movements' && method === 'POST') {
      const movement: StockMovement = {
        id: 'movement-1',
        itemName: items[0]?.name ?? 'Unknown item',
        type: body.type as StockMovement['type'],
        quantity: Number(body.quantity),
        reference: String(body.reference),
        createdAt: '2026-11-26',
      }
      movements.push(movement)
      if (items[0]) items[0].quantity += movement.quantity
      await route.fulfill({ json: movement })
      return
    }
    if (url.pathname === '/api/v1/loans' && method === 'GET') {
      await route.fulfill({ json: { items: loans, page: 1, pageSize: 10, totalItems: loans.length } })
      return
    }
    if (url.pathname === '/api/v1/loans' && method === 'POST') {
      const loan: Loan = {
        id: 'loan-1',
        itemName: items[0]?.name ?? 'Unknown item',
        borrower: String(body.borrower),
        quantity: Number(body.quantity),
        dueDate: String(body.dueDate),
        status: 'ACTIVE',
      }
      loans.push(loan)
      if (items[0]) items[0].quantity -= loan.quantity
      await route.fulfill({ json: loan })
      return
    }

    await route.fulfill({ status: 404, json: { message: `No test handler for ${method} ${url.pathname}` } })
  })

  await page.goto('/login')
  await page.getByLabel('Work email').fill('alex@example.org')
  await page.getByLabel('Password').fill('test-password')
  await page.getByRole('button', { name: 'Sign in' }).click()
  await expect(page.getByRole('heading', { name: 'Good day' })).toBeVisible()

  await page.getByRole('link', { name: 'Items' }).click()
  await page.getByRole('button', { name: 'Add item' }).click()
  await page.getByLabel('Item name').fill('Robotics kit')
  await page.getByLabel('Item code').fill('KIT-001')
  await page.getByLabel('Category').fill('Robotics')
  await page.getByLabel('Unit').fill('kit')
  await page.getByLabel('Reorder level').fill('2')
  const itemCreateResponse = page.waitForResponse((response) =>
    response.request().method() === 'POST' && new URL(response.url()).pathname === '/api/v1/items',
  )
  await page.getByRole('button', { name: 'Save item' }).click()
  await itemCreateResponse
  await expect(page.getByRole('link', { name: /Robotics kit/ })).toBeVisible()

  await page.getByRole('link', { name: 'Stock movements' }).click()
  await page.getByRole('button', { name: 'Record movement' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Record movement' }).click()
  await page.getByLabel('Item ID').fill('item-1')
  await page.getByLabel('Quantity').fill('5')
  await page.getByLabel('Reference').fill('PO-100')
  await page.getByRole('dialog').getByRole('button', { name: 'Record movement' }).click()
  await expect(page.getByRole('cell', { name: 'PO-100' })).toBeVisible()

  await page.getByRole('link', { name: 'Loans' }).click()
  await page.getByRole('button', { name: 'Check out equipment' }).click()
  await page.getByLabel('Item ID').fill('item-1')
  await page.getByLabel('Borrower').fill('Jamie Instructor')
  await page.getByLabel('Quantity').fill('1')
  await page.getByLabel('Due date').fill('2026-12-01')
  await page.getByRole('button', { name: 'Check out', exact: true }).click()
  await expect(page.getByRole('cell', { name: 'Jamie Instructor' })).toBeVisible()
})
