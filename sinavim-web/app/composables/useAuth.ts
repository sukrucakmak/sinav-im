import type { AuthResponse, User } from '~/utils/types'

const TOKEN_COOKIE = 'sinavim_token'

export function useAuth() {
  const token = useCookie<string | null>(TOKEN_COOKIE, {
    maxAge: 60 * 60 * 24 * 7,
    sameSite: 'lax',
    secure: !import.meta.dev,
  })
  const user = useState<User | null>('auth-user', () => null)
  const loggedIn = computed(() => !!token.value && !!user.value)

  function setSession(res: AuthResponse) {
    token.value = res.token
    user.value = res.user
  }

  function clear() {
    token.value = null
    user.value = null
  }

  /** Çerezde token varsa kullanıcı bilgisini yükler (SSR ve istemcide çalışır). */
  async function fetchUser() {
    if (!token.value) {
      user.value = null
      return null
    }
    if (user.value) return user.value
    try {
      user.value = await useApi()<User>('/auth/me')
    } catch (e) {
      // Yalnızca token geçersizse oturumu kapat; API geçici olarak erişilemezse çerezi koru.
      const status = (e as { statusCode?: number, status?: number })?.statusCode ?? (e as { status?: number })?.status
      if (status === 401 || status === 403) clear()
      else user.value = null
    }
    return user.value
  }

  async function logout() {
    clear()
    await navigateTo('/')
  }

  return { token, user, loggedIn, setSession, clear, fetchUser, logout }
}
