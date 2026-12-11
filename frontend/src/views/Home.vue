<template>
  <div class="home">
    <section class="hero">
      <img
        class="hero-media"
        :src="images.homeHero.src"
        :srcset="images.homeHero.srcset"
        :sizes="images.homeHero.sizes"
        :width="images.homeHero.width"
        :height="images.homeHero.height"
        alt="黄昏雪季海岸线与灯火小镇的宽幅风景"
        fetchpriority="high"
        decoding="async"
      />
      <div class="hero-veil" aria-hidden="true"></div>
      <div class="container hero-inner" v-reveal>
        <p class="eyebrow">器材 · 摄影师 · 化妆师</p>
        <h1 class="hero-title">让每一次拍摄，都从容而体面</h1>
        <p class="hero-note">严选摄影器材与专业影像服务，在安静的秩序里完成每一次创作。</p>
        <div class="hero-actions">
          <router-link to="/photographers" class="text-link">预约咨询</router-link>
          <a href="#services" class="text-link">了解服务</a>
        </div>
      </div>
    </section>

    <section class="works" aria-label="作品选辑">
      <div class="container">
        <div class="works-head" v-reveal>
          <p class="eyebrow">Selected Works</p>
          <h2 class="section-title">安静的影棚，克制的影像</h2>
        </div>

        <div class="work-grid">
          <div class="work-col">
            <figure
              v-for="(work, index) in works.slice(0, 2)"
              :key="work.title"
              class="work-item"
              v-reveal="{ delay: index * 60 }"
            >
              <div class="work-media">
                <img
                  :src="work.src"
                  :srcset="work.srcset"
                  :sizes="work.sizes"
                  :width="work.width"
                  :height="work.height"
                  :alt="work.alt"
                  loading="lazy"
                  decoding="async"
                />
              </div>
              <figcaption>
                <p class="work-title">{{ work.title }}</p>
                <p class="work-tag">{{ work.tag }}</p>
              </figcaption>
            </figure>
          </div>

          <div class="work-col center">
            <figure class="work-item" v-reveal="{ delay: 60 }">
              <div class="work-media">
                <img
                  :src="works[2].src"
                  :srcset="works[2].srcset"
                  :sizes="works[2].sizes"
                  :width="works[2].width"
                  :height="works[2].height"
                  :alt="works[2].alt"
                  loading="lazy"
                  decoding="async"
                />
              </div>
              <figcaption>
                <p class="work-title">{{ works[2].title }}</p>
                <p class="work-tag">{{ works[2].tag }}</p>
              </figcaption>
            </figure>
          </div>

          <div class="work-col">
            <figure
              v-for="(work, index) in works.slice(3)"
              :key="work.title"
              class="work-item"
              v-reveal="{ delay: index * 60 }"
            >
              <div class="work-media">
                <img
                  :src="work.src"
                  :srcset="work.srcset"
                  :sizes="work.sizes"
                  :width="work.width"
                  :height="work.height"
                  :alt="work.alt"
                  loading="lazy"
                  decoding="async"
                />
              </div>
              <figcaption>
                <p class="work-title">{{ work.title }}</p>
                <p class="work-tag">{{ work.tag }}</p>
              </figcaption>
            </figure>
          </div>
        </div>
      </div>
    </section>

    <section class="philosophy" aria-label="品牌理念">
      <div class="container philosophy-grid">
        <div class="philosophy-copy" v-reveal>
          <p class="eyebrow">Our Philosophy</p>
          <h2 class="section-title">安静的专业</h2>
          <p class="philosophy-text">
            我们相信，好的影像来自安静的现场。严选的器材、克制的审美与可靠的服务，
            让拍摄者只需专注于画面本身。
          </p>
          <p class="philosophy-text">
            从机身镜头到摄影师与化妆师，每一个环节都以专业为底线，以体面为尺度。
            不喧哗，自有声。
          </p>
        </div>
        <figure class="philosophy-media" v-reveal="{ delay: 60 }">
          <div class="arch-media">
            <img
              :src="portrait.src"
              :srcset="portrait.srcset"
              :sizes="portrait.sizes"
              :width="portrait.width"
              :height="portrait.height"
              :alt="portrait.alt"
              loading="lazy"
              decoding="async"
            />
          </div>
        </figure>
      </div>
    </section>

    <section id="services" class="services" aria-label="服务入口">
      <div class="container">
        <div class="services-head" v-reveal>
          <p class="eyebrow">Services</p>
          <h2 class="section-title">三种方式，开始一次拍摄</h2>
        </div>
        <div class="service-list">
          <router-link
            v-for="(service, index) in services"
            :key="service.title"
            :to="service.to"
            class="service-row"
            v-reveal="{ delay: index * 60 }"
          >
            <span class="service-index numeric">{{ service.index }}</span>
            <img
              class="service-media"
              :src="service.image.src"
              :srcset="service.image.srcset"
              :sizes="service.image.sizes"
              :width="service.image.width"
              :height="service.image.height"
              :alt="service.imageAlt"
              loading="lazy"
              decoding="async"
            />
            <span class="service-body">
              <span class="service-name">{{ service.title }}</span>
              <span class="service-desc">{{ service.description }}</span>
            </span>
            <span class="service-arrow" aria-hidden="true">→</span>
          </router-link>
        </div>
      </div>
    </section>

    <section class="featured" aria-label="精选器材">
      <div class="container">
        <div class="featured-head" v-reveal>
          <div>
            <p class="eyebrow">Featured Equipment</p>
            <h2 class="section-title">精选器材</h2>
          </div>
          <router-link to="/equipment" class="text-link">查看器材</router-link>
        </div>

        <AsyncSection
          :loading="loading"
          :error="error"
          :empty="!loading && !error && featured.length === 0"
          loading-label="正在精选器材"
          empty-label="暂无精选器材"
          @retry="loadFeatured"
        >
          <div class="featured-grid">
            <router-link
              v-for="(item, index) in featured"
              :key="item.id"
              :to="`/equipment/${item.id}`"
              class="featured-card"
              v-reveal="{ delay: index * 60 }"
            >
              <div class="featured-media">
                <ResourceImage
                  :images="item.images"
                  :alt="[item.name, item.categoryName].filter(Boolean).join(' · ')"
                  variant="equipment"
                  :resource="item"
                  ratio="4 / 5"
                  fit="contain"
                />
              </div>
              <div class="featured-info">
                <h3 class="featured-name">{{ item.name }}</h3>
                <p class="featured-category">{{ item.brand }}<template v-if="item.model"> · {{ item.model }}</template></p>
                <p class="featured-meta">
                  <PriceDisplay :value="item.dailyPrice" unit="/天" size="md" />
                  <span class="featured-status">{{ statusText(item.status) }}</span>
                </p>
                <span class="featured-link">查看详情</span>
              </div>
            </router-link>
          </div>
        </AsyncSection>
      </div>
    </section>

    <section class="process" aria-label="服务流程">
      <div class="container">
        <div class="process-grid">
          <div
            v-for="(step, index) in steps"
            :key="step.title"
            class="process-step"
            v-reveal="{ delay: index * 60 }"
          >
            <span class="process-index numeric">{{ step.index }}</span>
            <p class="process-title">{{ step.title }}</p>
            <p class="process-desc">{{ step.description }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="quote" aria-label="品牌引言">
      <div class="container quote-inner" v-reveal>
        <blockquote class="quote-text">好的影像，来自安静的现场。</blockquote>
        <cite class="quote-author">Spring 摄影团队</cite>
      </div>
    </section>

    <section class="cta" aria-label="预约咨询">
      <div class="container cta-inner" v-reveal>
        <h2 class="cta-title">准备好下一次拍摄了吗？</h2>
        <router-link to="/photographers" class="text-link">预约咨询</router-link>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { getEquipmentList, getCategoryList } from '@/api'
import AsyncSection from '@/components/AsyncSection.vue'
import ResourceImage from '@/components/ResourceImage.vue'
import PriceDisplay from '@/components/PriceDisplay.vue'
import { EDITORIAL_IMAGES } from '@/assets/images'

const images = EDITORIAL_IMAGES

const FEATURED_EQUIPMENT_IDS = [7, 6, 5, 3]

const loading = ref(false)
const error = ref(null)
const featured = ref([])

const STATUS_TEXT = {
  ON_SALE: '可租',
  OFF_SALE: '暂停租售',
  MAINTENANCE: '维修中'
}

const works = [
  {
    ...images.homeWorks[0],
    alt: '白色背景中的定焦镜头特写',
    title: '器材研究 · 白色影棚',
    tag: 'Equipment'
  },
  {
    ...images.homeWorks[1],
    alt: '影棚灯具反光罩与灯泡的细节特写',
    title: '灯光研究 · 反光罩',
    tag: 'Still Life'
  },
  {
    ...images.homeWorks[2],
    alt: '黄昏光线中的人像摄影作品',
    title: '人像拍摄 · 黄昏光线',
    tag: 'Portrait'
  },
  {
    ...images.homeWorks[3],
    alt: '化妆师为模特上妆的黑白工作照',
    title: '服务细节 · 后台妆面',
    tag: 'Beauty'
  },
  {
    ...images.homeWorks[4],
    alt: '深灰影调中的时尚人像作品',
    title: '时尚小品 · 影调人像',
    tag: 'Editorial'
  }
]

const portrait = {
  ...images.homePortrait,
  alt: '黑白人像，安静克制的摄影风格'
}

const services = [
  {
    index: '01',
    title: '器材租赁',
    description: '严选机身与镜头，按天计费，随取随用。',
    to: '/equipment',
    image: images.homeServices.equipment,
    imageAlt: '影棚白色背景中的镜头特写'
  },
  {
    index: '02',
    title: '摄影师预约',
    description: '按档期预约签约摄影师，风格匹配更从容。',
    to: '/photographers',
    image: images.homeServices.photographer,
    imageAlt: '影调安静的人像摄影作品'
  },
  {
    index: '03',
    title: '化妆师预约',
    description: '拍摄前的造型与妆面，交由专业的人完成。',
    to: '/makeup-artists',
    image: images.homeServices.makeup,
    imageAlt: '化妆师为模特上妆的黑白工作照'
  }
]

const steps = [
  { index: '01', title: '需求沟通', description: '说明拍摄场景与期望。' },
  { index: '02', title: '选择档期', description: '锁定器材与人员档期。' },
  { index: '03', title: '现场交付', description: '按时交付，安静配合。' },
  { index: '04', title: '归还结算', description: '清点归还，完成结算。' }
]

function statusText(status) {
  return STATUS_TEXT[status] || '查看详情'
}

async function loadFeatured() {
  loading.value = true
  error.value = null
  try {
    const [equipmentResponse, categoryResponse] = await Promise.all([
      getEquipmentList({}),
      getCategoryList()
    ])
    const categoryList = categoryResponse?.data || []
    const equipmentById = new Map((equipmentResponse?.data || []).map(item => [item.id, item]))
    featured.value = FEATURED_EQUIPMENT_IDS
      .map(id => equipmentById.get(id))
      .filter(Boolean)
      .map(item => ({
        ...item,
        categoryName: categoryList.find(category => category.id === item.categoryId)?.name || ''
      }))
  } catch (e) {
    error.value = e
  } finally {
    loading.value = false
  }
}

loadFeatured()
</script>

<style scoped>
.home {
  min-width: 0;
}

.hero {
  position: relative;
  min-height: min(84vh, 780px);
  display: flex;
  align-items: center;
  padding-block: clamp(88px, 11vw, 148px);
  overflow: hidden;
}

.hero-media {
  position: absolute;
  inset: 0;
  z-index: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: 68% 42%;
  filter: saturate(0.95) contrast(0.98) brightness(1.02);
}

.hero-veil {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: linear-gradient(90deg, rgba(242, 240, 234, 0.96) 0%, rgba(242, 240, 234, 0.84) 42%, rgba(242, 240, 234, 0.46) 100%);
}

.hero-inner {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.hero-title {
  margin: var(--space-5) 0 0;
  font-size: var(--text-3xl);
  font-weight: 400;
  line-height: var(--leading-none);
  letter-spacing: 0.01em;
  max-width: 18em;
}

.hero-note {
  max-width: 40em;
  margin-top: var(--space-5);
  color: var(--color-ink-soft);
  font-size: 15px;
  line-height: 1.9;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: var(--space-8);
  margin-top: var(--space-8);
}

.works {
  padding-block: var(--section-gap);
}

.works-head {
  margin-bottom: var(--space-12);
}

.section-title {
  margin: var(--space-3) 0 0;
  font-size: clamp(24px, 3.2vw, 36px);
  font-weight: 400;
  line-height: var(--leading-tight);
}

.work-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.32fr) minmax(0, 1fr);
  column-gap: 24px;
  align-items: start;
}

.work-col {
  display: flex;
  flex-direction: column;
  gap: var(--space-10);
  min-width: 0;
}

.work-col.center {
  margin-top: clamp(48px, 8vw, 120px);
}

.work-item {
  min-width: 0;
}

.work-media {
  overflow: hidden;
  background: var(--color-surface-deep);
}

.work-media img {
  display: block;
  width: 100%;
  height: auto;
  aspect-ratio: 4 / 5;
  object-fit: cover;
  filter: grayscale(0.85);
  transition: transform 700ms var(--ease);
}

.work-col.center .work-media img {
  aspect-ratio: 3 / 4;
}

.work-item:hover .work-media img {
  transform: scale(1.02);
}

.work-item figcaption {
  padding-top: var(--space-4);
  text-align: center;
}

.work-title {
  margin: 0;
  font-size: 17px;
  font-weight: 400;
  color: var(--color-ink);
}

.work-tag {
  margin: var(--space-2) 0 0;
  color: var(--color-muted);
  font-size: 10px;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.philosophy {
  padding-block: var(--section-gap);
  background: var(--color-surface);
  border-block: 1px solid var(--color-line);
}

.philosophy-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(0, 0.9fr);
  gap: clamp(40px, 6vw, 96px);
  align-items: center;
}

.philosophy-copy {
  max-width: 560px;
}

.philosophy-text {
  margin-top: var(--space-5);
  color: var(--color-ink-soft);
  font-size: 15px;
  line-height: 1.9;
}

.arch-media {
  overflow: hidden;
  border-radius: 999px 999px 0 0;
  background: var(--color-surface-deep);
}

.arch-media img {
  display: block;
  width: 100%;
  height: auto;
  aspect-ratio: 4 / 5;
  object-fit: cover;
  filter: grayscale(1);
}

.services {
  padding-block: var(--section-gap);
}

.services-head {
  margin-bottom: var(--space-8);
}

.service-list {
  border-top: 1px solid var(--color-line);
}

.service-row {
  display: grid;
  grid-template-columns: 44px 92px minmax(0, 1fr) auto;
  align-items: center;
  gap: clamp(16px, 3vw, 32px);
  min-height: 124px;
  padding-block: var(--space-6);
  border-bottom: 1px solid var(--color-line);
  color: var(--color-ink);
  text-decoration: none;
  transition: transform 500ms var(--ease);
}

.service-row:hover {
  transform: translateX(8px);
}

.service-index {
  color: var(--color-muted);
  font-size: 13px;
  letter-spacing: 0.08em;
}

.service-media {
  width: 92px;
  height: auto;
  aspect-ratio: 4 / 5;
  object-fit: cover;
  filter: grayscale(0.82);
}

.service-body {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

.service-name {
  font-size: 22px;
  font-weight: 400;
}

.service-desc {
  color: var(--color-muted);
  font-size: 14px;
}

.service-arrow {
  color: var(--color-ink);
  font-size: 18px;
  opacity: 0;
  transform: translateX(-8px);
  transition: opacity 400ms var(--ease), transform 400ms var(--ease);
}

.service-row:hover .service-arrow {
  opacity: 1;
  transform: translateX(0);
}

.featured {
  padding-block: var(--section-gap);
  background: var(--color-paper);
  border-block: 1px solid var(--color-line);
}

.featured-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-5);
  margin-bottom: var(--space-10);
}

.featured-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  column-gap: 24px;
  row-gap: var(--space-10);
}

.featured-card {
  min-width: 0;
  color: var(--color-ink);
  text-decoration: none;
}

.featured-media {
  overflow: hidden;
  background-color: #ffffff;
}

.featured-info {
  padding-top: var(--space-4);
}

.featured-name {
  margin: 0;
  font-size: 16px;
  font-weight: 500;
  line-height: 1.5;
}

.featured-category {
  margin: var(--space-1) 0 0;
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.featured-meta {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: var(--space-3);
}

.featured-meta :deep(.price-display) {
  font-weight: 500;
}

.featured-status {
  color: var(--color-muted);
  font-size: 12px;
}

.featured-link {
  display: inline-block;
  margin-top: var(--space-3);
  padding-bottom: 2px;
  border-bottom: 1px solid var(--color-ink);
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.process {
  padding-block: var(--section-gap);
}

.process-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-8);
}

.process-step {
  border-top: 1px solid var(--color-line);
  padding-top: var(--space-5);
}

.process-index {
  color: var(--color-muted);
  font-size: 13px;
  letter-spacing: 0.08em;
}

.process-title {
  margin: var(--space-3) 0 0;
  font-size: 16px;
  font-weight: 500;
}

.process-desc {
  margin-top: var(--space-2);
  color: var(--color-muted);
  font-size: 13px;
}

.quote {
  padding-block: var(--section-gap);
  background: var(--color-surface);
  border-block: 1px solid var(--color-line);
}

.quote-inner {
  text-align: center;
}

.quote-text {
  font-family: var(--font-display);
  font-size: clamp(28px, 4.4vw, 48px);
  font-weight: 500;
  line-height: 1.4;
}

.quote-author {
  display: block;
  margin-top: var(--space-5);
  color: var(--color-muted);
  font-size: 12px;
  font-style: normal;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.cta {
  padding-block: var(--section-gap);
}

.cta-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-6);
  text-align: center;
}

.cta-title {
  font-size: clamp(28px, 4vw, 44px);
  font-weight: 400;
  line-height: var(--leading-tight);
}

@media (max-width: 1023px) {
  .work-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .work-col.center {
    margin-top: 0;
    order: -1;
  }

  .featured-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .process-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 767px) {
  .work-grid {
    grid-template-columns: 1fr;
    row-gap: var(--space-8);
  }

  .work-col {
    gap: var(--space-8);
  }

  .philosophy-grid {
    grid-template-columns: 1fr;
  }

  .philosophy-media {
    order: -1;
    max-width: 420px;
  }

  .service-row {
  grid-template-columns: 32px 76px minmax(0, 1fr) auto;
  gap: var(--space-4);
    min-height: 96px;
  }

.service-media {
  width: 76px;
}

  .service-name {
    font-size: 18px;
  }

  .featured-grid {
    grid-template-columns: 1fr;
  }

  .process-grid {
    grid-template-columns: 1fr;
    gap: var(--space-5);
  }

  .featured-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
