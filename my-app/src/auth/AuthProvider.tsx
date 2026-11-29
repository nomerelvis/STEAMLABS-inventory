import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { ApiError, api } from '../api/client'
import type { Session, User } from '../api/types'

interface AuthContextValue {
  user: User | null
  loading: boolean
  error: string | null
  authBypass: boolean
  signIn(username: string, password: string): Promise<void>
  signOut(): Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

const devAuthBypass = import.meta.env.DEV && import.meta.env.VITE_DEV_AUTH_BYPASS === 'true'
const devSession: Session = {
  accessToken: '',
  user: {
    id: 'local-dev-admin',
    name: 'Local development admin',
    email: 'admin@localhost',
    role: 'ADMIN',
  },
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    if (devAuthBypass) {
      setSession(devSession)
      setLoading(false)
      return () => {
        active = false
      }
    }

    api.setSessionExpiredHandler(() => {
      if (active) setSession(null)
    })
    api.refresh()
      .then((nextSession) => {
        if (!active) return
        api.setSession(nextSession)
        setSession(nextSession)
      })
      .catch((cause: unknown) => {
        if (!active) return
        if (!(cause instanceof ApiError && cause.status === 401)) {
          setError(cause instanceof Error ? cause.message : 'Could not restore your session.')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
      api.setSessionExpiredHandler(null)
    }
  }, [])

  const signIn = useCallback(async (username: string, password: string) => {
    setError(null)
    const nextSession = await api.login(username, password)
    api.setSession(nextSession)
    setSession(nextSession)
  }, [])

  const signOut = useCallback(async () => {
    setError(null)
    try {
      await api.logout()
    } finally {
      api.setSession(null)
      setSession(null)
    }
  }, [])

  const value = useMemo<AuthContextValue>(() => ({
    user: session?.user ?? null,
    loading,
    error,
    authBypass: devAuthBypass,
    signIn,
    signOut,
  }), [session, loading, error, signIn, signOut])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used within AuthProvider')
  return value
}
