export default defineNuxtRouteMiddleware(async () => {
  const { fetchUser } = useAuth()
  if (await fetchUser()) {
    return navigateTo('/sinav/yeni')
  }
})
