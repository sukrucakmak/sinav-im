// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  compatibilityDate: '2026-12-01',
  modules: ['@nuxt/ui'],
  css: ['~/assets/css/main.css'],
  devtools: { enabled: false },
  ui: {
    colorMode: false,
  },
  app: {
    head: {
      htmlAttrs: { lang: 'tr' },
      title: 'sinav.im — İlkokul deneme sınavları',
      meta: [
        { name: 'viewport', content: 'width=device-width, initial-scale=1' },
        {
          name: 'description',
          content: 'İlkokul 3. ve 4. sınıf öğrencileri için MEB müfredatına uygun, süreli online deneme sınavları.',
        },
        { name: 'theme-color', content: '#4f46e5' },
      ],
      link: [{ rel: 'icon', type: 'image/svg+xml', href: '/favicon.svg' }],
    },
  },
  runtimeConfig: {
    // Sunucu tarafı proxy'nin API'ye ulaştığı adres. Docker'da NUXT_API_INTERNAL_URL=http://api:8080
    apiInternalUrl: 'http://localhost:8080',
  },
})
