import { describe, expect, it, vi } from 'vitest'
import { ApiError, HttpInventoryApi } from './client'
import { adaptPage, type Session } from './types'

const session: Session = {
  accessToken: 'fresh-access-token',
  user: {
    id: 'user-1',
    name: 'Alex Admin',
    email: 'alex@example.org',
    role: 'ADMIN',
  },
}

const adaptedBackendSession: Session = {
  accessToken: 'fresh-access-token',
  user: {
    id: '1',
    name: 'Alex Admin',
    email: 'admin@example.org',
    role: 'ADMIN',
  },
}

const backendSession = {
  accessToken: 'fresh-access-token',
  tokenType: 'Bearer',
  expiresIn: 900,
  user: {
    id: 1,
    username: 'admin',
    email: 'admin@example.org',
    fullName: 'Alex Admin',
    role: 'ADMIN',
    enabled: true,
  },
}

describe('HttpInventoryApi authentication', () => {
  it('sends the backend username field and adapts its token response', async () => {
    const fetchMock = vi.fn<typeof fetch>().mockResolvedValueOnce(Response.json(backendSession))
    vi.stubGlobal('fetch', fetchMock)

    const client = new HttpInventoryApi()
    const result = await client.login('admin', 'not-a-real-password')

    expect(fetchMock.mock.calls[0][0]).toBe('/api/v1/auth/login')
    expect(JSON.parse(String(fetchMock.mock.calls[0][1]?.body))).toEqual({
      username: 'admin',
      password: 'not-a-real-password',
    })
    expect(result).toEqual(adaptedBackendSession)
  })

  it('refreshes once after a 401 and retries with the new access token', async () => {
    const fetchMock = vi.fn<typeof fetch>()
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(Response.json(backendSession))
      .mockResolvedValueOnce(Response.json({
        content: [],
        page: 1,
        size: 10,
        totalElements: 0,
      }))
    vi.stubGlobal('fetch', fetchMock)

    const client = new HttpInventoryApi()
    client.setSession({ ...session, accessToken: 'expired-access-token' })
    await client.getItems({ page: 1, pageSize: 10 })

    expect(fetchMock).toHaveBeenCalledTimes(3)
    const refreshRequest = fetchMock.mock.calls[1]
    expect(refreshRequest[0]).toBe('/api/v1/auth/refresh')
    expect(new Headers(refreshRequest[1]?.headers).has('Authorization')).toBe(false)
    const retryRequest = fetchMock.mock.calls[2]
    expect(new Headers(retryRequest[1]?.headers).get('Authorization')).toBe('Bearer fresh-access-token')
  })

  it('clears the token and signals session expiry when refresh is rejected', async () => {
    const fetchMock = vi.fn<typeof fetch>()
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(new Response('Refresh expired', { status: 401 }))
    vi.stubGlobal('fetch', fetchMock)

    const client = new HttpInventoryApi()
    client.setSession({ ...session, accessToken: 'expired-access-token' })
    const onExpired = vi.fn()
    client.setSessionExpiredHandler(onExpired)

    await expect(client.getItems({ page: 1, pageSize: 10 })).rejects.toBeInstanceOf(ApiError)
    expect(onExpired).toHaveBeenCalledOnce()

    fetchMock.mockResolvedValueOnce(Response.json({ content: [], page: 0, size: 10, totalElements: 0 }))
    await client.getItems({ page: 1, pageSize: 10 })
    expect(new Headers(fetchMock.mock.calls[2][1]?.headers).has('Authorization')).toBe(false)
  })

  it('logs out after the single retry is also unauthorized', async () => {
    const fetchMock = vi.fn<typeof fetch>()
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(Response.json(backendSession))
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
    vi.stubGlobal('fetch', fetchMock)

    const client = new HttpInventoryApi()
    client.setSession({ ...session, accessToken: 'expired-access-token' })
    const onExpired = vi.fn()
    client.setSessionExpiredHandler(onExpired)

    await expect(client.getItems({ page: 1, pageSize: 10 })).rejects.toBeInstanceOf(ApiError)
    expect(onExpired).toHaveBeenCalledOnce()
  })
})

describe('adaptPage', () => {
  it('rejects a response that does not match the typed collection contract', () => {
    expect(() => adaptPage<{ id: string }>({ items: 'not-an-array' })).toThrow(
      'The server returned a collection in an unsupported format.',
    )
  })
})

describe('HttpInventoryApi reimbursement filtering', () => {
  it('maps the UI pending status to the backend requested status', async () => {
    const fetchMock = vi.fn<typeof fetch>().mockResolvedValueOnce(Response.json({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
    }))
    vi.stubGlobal('fetch', fetchMock)

    await new HttpInventoryApi().getClaims({
      page: 1,
      pageSize: 10,
      status: 'PENDING',
    })

    expect(fetchMock.mock.calls[0][0]).toBe('/api/v1/reimbursements?page=0&size=10&status=REQUESTED')
  })
})
