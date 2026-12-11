<template>
  <section class="app-page" :style="{ '--app-page-max-width': maxWidth }">
    <header v-if="title || subtitle || $slots.actions" class="app-page-header">
      <div class="app-page-heading">
        <h1 v-if="title" class="app-page-title">{{ title }}</h1>
        <p v-if="subtitle" class="app-page-subtitle">{{ subtitle }}</p>
      </div>
      <div v-if="$slots.actions" class="app-page-actions">
        <slot name="actions" />
      </div>
    </header>

    <div v-if="$slots.toolbar" class="app-page-toolbar">
      <slot name="toolbar" />
    </div>

    <div class="app-page-body">
      <slot />
    </div>

    <footer v-if="$slots.footer" class="app-page-footer">
      <slot name="footer" />
    </footer>
  </section>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: ''
  },
  subtitle: {
    type: String,
    default: ''
  },
  maxWidth: {
    type: String,
    default: 'var(--container)'
  }
})
</script>

<style scoped>
.app-page {
  width: 100%;
  min-width: 0;
  max-width: var(--app-page-max-width);
  margin-inline: auto;
  padding: clamp(40px, 6vw, 72px) var(--gutter) clamp(64px, 8vw, 112px);
}

.app-page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-5);
  padding-bottom: var(--space-6);
  margin-bottom: var(--space-8);
  border-bottom: 1px solid var(--color-line);
}

.app-page-heading {
  min-width: 0;
}

.app-page-title {
  margin: 0;
  color: var(--color-ink);
  font-size: clamp(26px, 3.4vw, 40px);
  font-weight: 400;
  line-height: var(--leading-tight);
  letter-spacing: 0.01em;
}

.app-page-subtitle {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 14px;
  line-height: 1.8;
}

.app-page-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.app-page-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: var(--space-4);
  margin-bottom: var(--space-6);
}

.app-page-body {
  min-width: 0;
}

.app-page-footer {
  margin-top: var(--space-8);
}

@media (max-width: 767px) {
  .app-page-header,
  .app-page-toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .app-page-actions {
    justify-content: flex-start;
  }
}
</style>
