<script setup>
import { computed } from 'vue'

/**
 * 菜品图片（通用组件）
 * 有真实图片则显示图片；无图或加载失败时按菜品名摘取关键词，渲染对应的食物插画占位，
 * 使无图菜品在列表/详情中呈现"具体的菜品样式"而非单一灰色占位。
 */
const props = defineProps({
  src: { type: String, default: '' },
  name: { type: String, default: '' },
  size: { type: Number, default: 56 },
  radius: { type: Number, default: 8 }
})

const boxStyle = computed(() => ({
  width: props.size + 'px',
  height: props.size + 'px',
  borderRadius: props.radius + 'px'
}))

/**
 * 依据菜品名匹配插画类型（按优先级从上到下命中）
 * - drink  : 奶茶/果茶/果汁/汽水/豆浆
 * - fruit  : 果切/瓜果
 * - hotpot : 麻辣烫/火锅/加料
 * - noodle : 面/粉
 * - rice   : 饭/套餐
 * - fried  : 鸡/堡/薯条/热狗
 * - snack  : 煎饼/蛋/粥/糕点
 * - default: 通用餐盘
 */
const type = computed(() => {
  const n = (props.name || '').trim()
  const rules = [
    ['drink', /奶茶|啵啵|多多|椰椰|养乐多|百香果|橙汁|果茶|可乐|豆浆|茶|饮/],
    ['fruit', /果|瓜|苹果|香蕉|圣女果|枣|橙/],
    ['hotpot', /麻|烫|火锅|豆皮|肥牛|加料/],
    ['noodle', /面|粉/],
    ['rice', /饭|套餐|牛柳|扒|酸菜/],
    ['fried', /鸡|堡|翅|薯条|米花|热狗|鸡块/],
    ['snack', /煎饼|蛋|粥|面包|薯片|礼包/]
  ]
  for (const [key, re] of rules) {
    if (re.test(n)) return key
  }
  return 'default'
})
</script>

<template>
  <el-image :src="src || ''" fit="cover" :style="boxStyle" class="dish-img-el">
    <template #error>
      <div class="dish-ph" :class="`ph-${type}`" :style="{ borderRadius: radius + 'px' }">
        <!-- 盖浇饭碗 -->
        <svg v-if="type === 'rice'" viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <path d="M10 26 C10 38 18 46 28 46 C38 46 46 38 46 26 Z" fill="#FFFFFF" stroke="#F0D9AC" stroke-width="2" />
          <ellipse cx="28" cy="26" rx="18" ry="7" fill="#F4FBE8" stroke="#D7E9C6" stroke-width="2" />
          <circle cx="22" cy="25" r="3" fill="#FFC94D" />
          <circle cx="32" cy="27" r="3" fill="#79B851" />
          <circle cx="34" cy="22" r="2.5" fill="#E2504F" />
          <path d="M18 14 C16 10 20 8 18 4" stroke="#F5C56E" stroke-width="2.2" fill="none" stroke-linecap="round" />
          <path d="M30 17 C28 13 32 11 30 7" stroke="#F5C56E" stroke-width="2.2" fill="none" stroke-linecap="round" />
        </svg>
        <!-- 牛肉面碗 -->
        <svg v-else-if="type === 'noodle'" viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <path d="M8 28 C8 40 17 48 28 48 C39 48 48 40 48 28 Z" fill="#FFFFFF" stroke="#EFD6AA" stroke-width="2" />
          <ellipse cx="28" cy="28" rx="17" ry="6" fill="#FFF6DC" stroke="#EEDCAF" stroke-width="2" />
          <path d="M18 26 q3 -3 7 0 q4 3 8 0 q4 -3 7 0" stroke="#E9B44C" stroke-width="2.4" fill="none" stroke-linecap="round" />
          <path d="M17 30 q3 -3 7 0 q4 3 8 0 q4 -3 7 0" stroke="#E9B44C" stroke-width="2.4" fill="none" stroke-linecap="round" />
          <ellipse cx="24" cy="25" rx="4.5" ry="3.4" fill="#FFFFFF" stroke="#F3D58A" stroke-width="1.6" />
          <circle cx="24" cy="24" r="2" fill="#F9A825" />
          <path d="M42 36 L36 10" stroke="#C99B6A" stroke-width="2.6" fill="none" stroke-linecap="round" />
          <path d="M46 34 L40 8" stroke="#C99B6A" stroke-width="2.6" fill="none" stroke-linecap="round" />
        </svg>
        <!-- 奶茶杯 -->
        <svg v-else-if="type === 'drink'" viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <path d="M16 15 H40 C40 26 41 38 36 46 H20 C15 38 16 26 16 15 Z" fill="#FFFFFF" stroke="#D9BEA0" stroke-width="2" />
          <path d="M18 28 H38 L36 44 Q28 46.5 20 44 Z" fill="#EFD3AE" />
          <circle cx="25" cy="39" r="1.8" fill="#70442B" />
          <circle cx="30" cy="40" r="1.8" fill="#70442B" />
          <circle cx="35" cy="39" r="1.8" fill="#70442B" />
          <rect x="14" y="11" width="28" height="7" rx="3.5" fill="#B39DDB" />
          <rect x="37" y="4" width="4.2" height="18" rx="2.1" fill="#FF8A65" transform="rotate(16 39 13)" />
        </svg>
        <!-- 水果切盘 -->
        <svg v-else-if="type === 'fruit'" viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <path d="M8 30 C8 42 20 48 28 48 C36 48 48 42 48 30 Z" fill="#FFFFFF" stroke="#E5D8BC" stroke-width="2" />
          <path d="M15 26 a9 9 0 0 1 18 0 z" fill="#FF6B6B" stroke="#73B844" stroke-width="2" />
          <circle cx="22" cy="27" r="1.1" fill="#7A2E2E" />
          <circle cx="26" cy="29" r="1.1" fill="#7A2E2E" />
          <rect x="36" y="24" width="9" height="9" rx="2.5" fill="#FFC300" />
          <rect x="34" y="36" width="9" height="9" rx="2.5" fill="#FB8C00" transform="rotate(-12 38 40)" />
        </svg>
        <!-- 汉堡套餐 -->
        <svg v-else-if="type === 'fried'" viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <path d="M12 24 a16 10 0 0 1 32 0 z" fill="#F6B13D" stroke="#E29A25" stroke-width="2" />
          <circle cx="20" cy="18" r="1.5" fill="#FFF3E0" />
          <circle cx="27" cy="16" r="1.5" fill="#FFF3E0" />
          <circle cx="35" cy="18" r="1.5" fill="#FFF3E0" />
          <rect x="14" y="24" width="28" height="7" rx="3.5" fill="#8D6E63" />
          <path d="M14 32 q4 -3 8 0 q4 3 8 0 q4 -3 8 0 q4 3 8 0" fill="#7CB342" />
          <rect x="16" y="35" width="24" height="7" rx="3.5" fill="#F2D391" />
        </svg>
        <!-- 麻辣烫 -->
        <svg v-else-if="type === 'hotpot'" viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <path d="M10 30 C10 42 19 49 28 49 C37 49 46 42 46 30 Z" fill="#FFFFFF" stroke="#F0C8A8" stroke-width="2" />
          <ellipse cx="28" cy="30" rx="18" ry="6.5" fill="#D94A38" />
          <path d="M13 27 C17 19 22 17 27 20" stroke="#7CB342" stroke-width="2.4" fill="none" stroke-linecap="round" />
          <path d="M43 27 C39 19 34 17 29 20" stroke="#F9A825" stroke-width="2.4" fill="none" stroke-linecap="round" />
          <path d="M20 15 C18 11 22 9 20 5" stroke="#E8844F" stroke-width="2.2" fill="none" stroke-linecap="round" />
          <path d="M34 17 C32 13 36 11 34 7" stroke="#E8844F" stroke-width="2.2" fill="none" stroke-linecap="round" />
        </svg>
        <!-- 煎饼点心 -->
        <svg v-else-if="type === 'snack'" viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <ellipse cx="28" cy="30" rx="17" ry="14" fill="#F7C873" stroke="#E4A844" stroke-width="2" />
          <ellipse cx="28" cy="30" rx="11" ry="8.5" fill="#FBD995" />
          <path d="M14 27 A16 9 0 0 1 42 27" stroke="#F1BC64" stroke-width="2" fill="none" />
          <path d="M18 33 A13 7 0 0 1 38 33" stroke="#F1BC64" stroke-width="2" fill="none" />
        </svg>
        <!-- 通用餐盘 -->
        <svg v-else viewBox="0 0 56 56" xmlns="http://www.w3.org/2000/svg">
          <ellipse cx="28" cy="38" rx="21" ry="8" fill="#FFFFFF" stroke="#E4D3B5" stroke-width="2" />
          <path d="M14 34 C14 22 42 22 42 34 Z" fill="#F9DFB0" stroke="#E8C48A" stroke-width="2" />
          <circle cx="28" cy="19" r="3.5" fill="#E8C48A" />
          <path d="M22 13 C20 9 24 7 22 3" stroke="#D9A767" stroke-width="2" fill="none" stroke-linecap="round" />
          <path d="M34 13 C32 9 36 7 34 3" stroke="#D9A767" stroke-width="2" fill="none" stroke-linecap="round" />
        </svg>
      </div>
    </template>
  </el-image>
</template>

<style scoped>
.dish-img-el { display: block; flex-shrink: 0; }
.dish-ph { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; overflow: hidden; }
.dish-ph svg { width: 100%; height: 100%; display: block; }
.ph-rice { background: linear-gradient(135deg, #fff7e8 0%, #ffe3b8 100%); }
.ph-noodle { background: linear-gradient(135deg, #fff3ec 0%, #ffddcb 100%); }
.ph-drink { background: linear-gradient(135deg, #f6f1ff 0%, #e3d6ff 100%); }
.ph-fruit { background: linear-gradient(135deg, #f1fbef 0%, #d8f0d0 100%); }
.ph-fried { background: linear-gradient(135deg, #fff6e6 0%, #fbd9a8 100%); }
.ph-hotpot { background: linear-gradient(135deg, #fff0ea 0%, #ffd2c2 100%); }
.ph-snack { background: linear-gradient(135deg, #fffde8 0%, #fff0a8 100%); }
.ph-default { background: linear-gradient(135deg, #f6f7fb 0%, #e3e7f2 100%); }
</style>