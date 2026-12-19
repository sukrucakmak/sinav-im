<template>
  <div>
    <section class="bg-gradient-to-br from-indigo-600 to-violet-600 text-white">
      <div class="max-w-5xl mx-auto px-4 py-16 sm:py-24 grid md:grid-cols-2 gap-10 items-center">
        <div>
          <p class="inline-block rounded-full bg-white/15 px-3 py-1 text-sm font-semibold mb-4">
            İlkokul 3. ve 4. sınıflar
          </p>
          <h1 class="text-4xl sm:text-5xl font-extrabold leading-tight">
            Öğrendiklerini süreli deneme sınavlarıyla pekiştir!
          </h1>
          <p class="mt-4 text-lg text-indigo-100">
            Gördüğün konuları seç, 10 ya da 20 soruluk sınavını başlat. Kalan süreni ve her soruya
            harcadığın süreyi anlık olarak gör, sonunda çözümlerle birlikte sonucunu öğren.
          </p>
          <div class="mt-8 flex flex-wrap gap-3">
            <UButton :to="loggedIn ? '/sinav/yeni' : '/kayit'" size="xl" color="neutral" variant="solid"
              class="bg-white text-indigo-700 hover:bg-indigo-50" icon="i-lucide-rocket">
              {{ loggedIn ? 'Sınava başla' : 'Ücretsiz üye ol' }}
            </UButton>
            <NuxtLink v-if="!loggedIn" to="/giris"
              class="inline-flex items-center rounded-md px-4 py-2.5 text-base font-medium text-white ring-1 ring-inset ring-white/60 hover:bg-white/10">
              Giriş yap
            </NuxtLink>
          </div>
        </div>
        <div class="hidden md:block">
          <div class="rounded-3xl bg-white text-slate-800 p-6 shadow-2xl rotate-1">
            <div class="flex justify-between text-sm font-bold mb-4">
              <span class="text-indigo-600">Soru 3 / 10</span>
              <span class="tabular text-emerald-600"><UIcon name="i-lucide-timer" class="align-middle" /> 12:48</span>
            </div>
            <p class="font-semibold text-lg mb-4">352 sayısının onlar basamağındaki rakam kaçtır?</p>
            <div class="grid gap-2">
              <div v-for="(o, i) in ['3', '5', '2', '50']" :key="o"
                class="rounded-xl border-2 px-4 py-2 font-semibold"
                :class="i === 1 ? 'border-indigo-500 bg-indigo-50' : 'border-slate-200'">
                {{ OPTION_LETTERS[i] }}) {{ o }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="max-w-5xl mx-auto px-4 py-14 grid sm:grid-cols-3 gap-6">
      <div v-for="f in features" :key="f.title" class="rounded-2xl bg-white p-6 shadow-sm border border-slate-200">
        <UIcon :name="f.icon" class="size-9 text-indigo-600" />
        <h3 class="mt-3 font-bold text-lg">{{ f.title }}</h3>
        <p class="mt-1 text-slate-600">{{ f.text }}</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
const { loggedIn } = useAuth()

const features = [
  {
    icon: 'i-lucide-book-open-check',
    title: 'Müfredata uygun',
    text: 'MEB 3. ve 4. sınıf matematik ile 3. sınıf Türkçe, fen bilimleri, hayat bilgisi ve İngilizce programlarındaki tüm temalara ve öğrenme çıktılarına göre hazırlanmış sorular.',
  },
  {
    icon: 'i-lucide-list-checks',
    title: 'Konu aralığını sen seç',
    text: 'Hangi konudan hangi konuya kadar gördüysen o aralıktan dengeli şekilde soru gelir.',
  },
  {
    icon: 'i-lucide-timer',
    title: 'Süre takibi',
    text: 'Sınav boyunca kalan süreyi ve her soruda ne kadar zaman harcadığını anlık takip et.',
  },
]
</script>
