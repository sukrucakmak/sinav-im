/**
 * /api altındaki Spring Boot API'ye istek atar; oturum token'ını ekler.
 * SSR sırasında da aynı yol (Nitro proxy) kullanılır.
 */
export function useApi() {
  const token = useCookie<string | null>('sinavim_token')
  return $fetch.create({
    baseURL: '/api',
    onRequest({ options }) {
      if (token.value) {
        const headers = new Headers(options.headers as HeadersInit)
        headers.set('Authorization', `Bearer ${token.value}`)
        options.headers = headers
      }
    },
    onResponseError({ response }) {
      if (response.status === 401 && token.value) {
        token.value = null
        useState('auth-user').value = null
      }
    },
  })
}
