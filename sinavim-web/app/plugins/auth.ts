// Sayfa ilk yüklenirken (SSR) kullanıcı bilgisini hazırlar; menü doğru görünsün.
export default defineNuxtPlugin(async () => {
  await useAuth().fetchUser()
})
