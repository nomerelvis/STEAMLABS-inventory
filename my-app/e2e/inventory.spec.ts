import { expect, request, test } from '@playwright/test'

declare const process: {
  env: Record<string, string | undefined>
}

const adminUsername = process.env.E2E_ADMIN_USERNAME
const adminPassword = process.env.E2E_ADMIN_PASSWORD

test('real backend login, item creation, stock receipt and issue', async ({ page }) => {
  test.setTimeout(120_000)
  expect(adminUsername, 'Set E2E_ADMIN_USERNAME in the PowerShell terminal.').toBeTruthy()
  expect(adminPassword, 'Set E2E_ADMIN_PASSWORD in the PowerShell terminal.').toBeTruthy()

  const backend = await request.newContext({ baseURL: 'http://localhost:8080' })
  try {
    const login = await backend.post('/api/v1/auth/login', {
      data: { username: adminUsername, password: adminPassword },
    })
    expect(login.status(), 'Admin login to the real backend should succeed.').toBe(200)
    const session = await login.json() as { accessToken: string }
    expect(session.accessToken).toBeTruthy()
    const headers = { Authorization: `Bearer ${session.accessToken}` }

    const locationResponse = await backend.get('/api/v1/locations?page=0&size=100', { headers })
    expect(locationResponse.ok(), 'Could not load inventory locations.').toBeTruthy()
    const locationPage = await locationResponse.json() as {
      content: Array<{ id: number }>
    }
    let locationId = locationPage.content[0]?.id
    if (locationId === undefined) {
      const createdLocation = await backend.post('/api/v1/locations', {
        headers,
        data: {
          name: `E2E Storage ${Date.now()}`,
          type: 'STORE',
          county: 'Nairobi',
          active: true,
        },
      })
      expect(createdLocation.status(), 'Could not create an E2E stock location.').toBe(201)
      const location = await createdLocation.json() as { id: number }
      locationId = location.id
    }

    await page.goto('/login')
    await page.getByLabel('Username').fill(adminUsername!)
    await page.getByLabel('Password').fill(adminPassword!)
    const loginResponsePromise = page.waitForResponse((response) =>
      response.request().method() === 'POST'
      && new URL(response.url()).pathname === '/api/v1/auth/login',
    )
    await page.getByRole('button', { name: 'Sign in' }).click()
    const loginResponse = await loginResponsePromise
    expect(loginResponse.status()).toBe(200)
    const loginBody = loginResponse.request().postDataJSON() as Record<string, unknown>
    expect(loginBody).toHaveProperty('username')
    expect(loginBody).not.toHaveProperty('email')
    await expect(page.getByRole('heading', { name: 'Good day' })).toBeVisible()

    const unique = Date.now()
    const sku = `E2E-${unique}`
    await page.getByRole('link', { name: 'Items' }).click()
    await page.getByRole('button', { name: 'Add item' }).click()
    await page.getByLabel('Item name').fill(`E2E inventory ${unique}`)
    await page.getByLabel('Item code').fill(sku)
    await page.getByLabel('Category').fill(`E2E category ${unique}`)
    await page.getByLabel('Unit').fill('each')
    await page.getByLabel('Reorder level').fill('1')
    const createPromise = page.waitForResponse((response) =>
      response.request().method() === 'POST'
      && new URL(response.url()).pathname === '/api/v1/items',
    )
    await page.getByRole('button', { name: 'Save item' }).click()
    const createResponse = await createPromise
    expect(createResponse.status()).toBe(201)
    const item = await createResponse.json() as { id: number }
    await expect(page.getByRole('link', { name: new RegExp(sku) })).toBeVisible()

    await page.getByRole('link', { name: 'Stock movements' }).click()
    await page.getByRole('button', { name: 'Record movement' }).click()
    const dialog = page.getByRole('dialog')
    await dialog.getByLabel('Item ID').fill(String(item.id))
    await dialog.getByLabel('Location ID').fill(String(locationId))
    await dialog.getByLabel('Quantity').fill('5')
    await dialog.getByLabel('Reference').fill(`RECEIVE-${unique}`)
    const receivePromise = page.waitForResponse((response) =>
      response.request().method() === 'POST'
      && new URL(response.url()).pathname === '/api/v1/stock/receive',
    )
    await dialog.getByRole('button', { name: 'Record movement' }).click()
    expect((await receivePromise).status()).toBe(201)
    await expect(page.getByRole('cell', { name: `RECEIVE-${unique}` })).toBeVisible()

    await page.getByRole('button', { name: 'Record movement' }).click()
    const issueDialog = page.getByRole('dialog')
    await issueDialog.getByLabel('Item ID').fill(String(item.id))
    await issueDialog.getByLabel('Movement type').selectOption('ISSUE')
    await issueDialog.getByLabel('Location ID').fill(String(locationId))
    await issueDialog.getByLabel('Quantity').fill('2')
    await issueDialog.getByLabel('Reference').fill(`ISSUE-${unique}`)
    const issuePromise = page.waitForResponse((response) =>
      response.request().method() === 'POST'
      && new URL(response.url()).pathname === '/api/v1/stock/issue',
    )
    await issueDialog.getByRole('button', { name: 'Record movement' }).click()
    expect((await issuePromise).status()).toBe(201)
    await expect(page.getByRole('cell', { name: `ISSUE-${unique}` })).toBeVisible()

    const levels = await backend.get(`/api/v1/stock/levels?page=0&size=100&locationId=${locationId}`, { headers })
    expect(levels.ok(), 'Could not verify the persisted stock balance.').toBeTruthy()
    const levelPage = await levels.json() as {
      content: Array<{ itemId: number; quantity: number }>
    }
    expect(levelPage.content.find((level) => level.itemId === item.id)?.quantity).toBe(3)
  } finally {
    await backend.dispose()
  }
})
