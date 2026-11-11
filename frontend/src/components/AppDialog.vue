<script setup>
import { onMounted, ref } from 'vue'
import { X } from 'lucide-vue-next'
defineProps({ title: String, busy: Boolean })
const emit = defineEmits(['close'])
const dialog = ref(null)
onMounted(() => dialog.value.showModal())
</script>
<template>
  <dialog ref="dialog" class="modal" aria-labelledby="dialog-title" @cancel.prevent="!busy && emit('close')" @click="(event) => event.target === dialog && !busy && emit('close')">
    <div class="modal-heading"><h2 id="dialog-title">{{ title }}</h2><button class="icon-button" type="button" title="关闭" aria-label="关闭" :disabled="busy" @click="emit('close')"><X :size="20" /></button></div>
    <slot />
  </dialog>
</template>
