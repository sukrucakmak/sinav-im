export default defineNuxtRouteMiddleware(async (to) => {
  const { fetchUser } = useAuth()
  const user = await fetchUser()
  if (!user) {
    return navigateTo({ path: '/giris', query: { next: to.fullPath } })
  }
})
