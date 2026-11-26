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

describe('HttpInventoryApi authentication', () => {
  it('refreshes once after a 401 and retries with the new access token', async () => {
    const fetchMock = vi.fn<typeof fetch>()
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(Response.json(session))
      .mockResolvedValueOnce(Response.json({
        items: [],
        page: 1,
        pageSize: 10,
        totalItems: 0,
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

    fetchMock.mockResolvedValueOnce(Response.json({ items: [], page: 1, pageSize: 10, totalItems: 0 }))
    await client.getItems({ page: 1, pageSize: 10 })
    expect(new Headers(fetchMock.mock.calls[2][1]?.headers).has('Authorization')).toBe(false)
  })

  it('logs out after the single retry is also unauthorized', async () => {
    const fetchMock = vi.fn<typeof fetch>()
    fetchMock
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(Response.json(session))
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
