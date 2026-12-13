// Tarayıcı ve SSR istekleri /api/** üzerinden Spring Boot API'ye aktarılır.
// Böylece tek alan adı (sinav.im) kullanılır ve CORS gerekmez.
export default defineEventHandler((event) => {
  const { apiInternalUrl } = useRuntimeConfig(event)
  return proxyRequest(event, apiInternalUrl.replace(/\/$/, '') + event.path)
})
