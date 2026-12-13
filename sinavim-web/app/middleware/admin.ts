export default defineNuxtRouteMiddleware(async (to) => {
  const { fetchUser } = useAuth()
  const user = await fetchUser()
  if (!user) {
    return navigateTo({ path: '/giris', query: { next: to.fullPath } })
  }
  if (user.role !== 'ADMIN') {
    return abortNavigation(createError({ statusCode: 403, statusMessage: 'Bu sayfaya erişim yetkiniz yok.' }))
  }
})
