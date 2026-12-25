<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { memberApi } from '@xywm/shared'

/**
 * 会员中心（B-10 会员服务）
 * 展示会员状态与权益，选择月卡/年卡开通；开通后商家发布的会员专享券可用、订单优先配送
 */
const router = useRouter()
const member = ref(null)
const loading = ref(false)
const opening = ref(false)

const fetchMember = async () => {
  try {
    member.value = await memberApi.getMyMember()
  } catch (e) { /* 拦截器已提示 */ }
}
onMounted(fetchMember)

const plans = [
  { cycleType: 'MONTH', name: '月度会员', desc: '30 天专享权益', price: '¥ 9.9', priceNote: '/ 月', tag: '热销' },
  { cycleType: 'YEAR', name: '年度会员', desc: '365 天专享权益', price: '¥ 88', priceNote: '/ 年', tag: '超值' }
]

const open = async (plan) => {
  try {
    await ElMessageBox.confirm(
      `确定开通「${plan.name}」吗？开通后立即生效，已有有效期将自动顺延。`,
      '开通会员',
      { type: 'warning', confirmButtonText: '立即开通' }
    )
  } catch (e) { return }
  opening.value = true
  try {
    await memberApi.openMember(plan.cycleType)
    ElMessage.success('开通成功，欢迎加入会员')
    member.value = await memberApi.getMyMember()
  } catch (e) { /* 拦截器已提示 */ } finally {
    opening.value = false
  }
}

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')
</script>

<template>
  <div class="member-page">
    <el-page-header @back="router.back()">
      <template #content><span class="page-title">会员中心</span></template>
    </el-page-header>

    <div v-loading="loading" class="member-body">
      <!-- 会员状态卡片 -->
      <div class="status-card" :class="{ active: member?.active }">
        <div class="status-icon">
          <el-icon :size="30"><Medal /></el-icon>
        </div>
        <div class="status-info">
          <div class="status-title">
            校园外卖会员
            <el-tag v-if="member?.active" type="success" effect="dark" size="small">生效中</el-tag>
            <el-tag v-else type="info" effect="dark" size="small">未开通</el-tag>
          </div>
          <div v-if="member?.active" class="status-detail">
            {{ member.cycleType === 'YEAR' ? '年度会员' : '月度会员' }} · 到期 {{ fmtTime(member.endTime) }}
          </div>
          <div v-else class="status-detail">开通会员，解锁会员专享优惠券与订单优先配送</div>
        </div>
      </div>

      <!-- 会员权益 -->
      <el-card class="section" shadow="never">
        <template #header><span>会员权益</span></template>
        <div class="benefit">
          <el-icon :size="26" color="#ff7315"><Ticket /></el-icon>
          <div class="benefit-text">
            <div class="benefit-title">会员专享优惠券</div>
            <div class="benefit-desc">可使用商家发布的会员专享满减券，多档门限额满足各类消费</div>
          </div>
        </div>
        <div class="benefit">
          <el-icon :size="26" color="#ff7315"><Van /></el-icon>
          <div class="benefit-text">
            <div class="benefit-title">订单优先配送</div>
            <div class="benefit-desc">会员订单在商家端置顶优先处理，配送更快一步</div>
          </div>
        </div>
      </el-card>

      <!-- 套餐选择 -->
      <el-card class="section" shadow="never">
        <template #header><span>选择套餐</span></template>
        <div class="plan-list">
          <div
            v-for="p in plans"
            :key="p.cycleType"
            class="plan-card"
            :class="{ recommend: p.cycleType === 'YEAR' }"
          >
            <div v-if="p.tag" class="plan-tag">{{ p.tag }}</div>
            <div class="plan-name">{{ p.name }}</div>
            <div class="plan-desc">{{ p.desc }}</div>
            <div class="plan-price">
              {{ p.price }}<span class="plan-note">{{ p.priceNote }}</span>
            </div>
            <el-button
              type="primary"
              round
              class="plan-btn"
              :loading="opening"
              @click="open(p)"
            >
              {{ p.cycleType === (member?.cycleType) && member?.active ? '续费' : '立即开通' }}
            </el-button>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.member-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 90px; }
.page-title { font-weight: 600; }
.member-body { margin-top: 12px; }
.status-card {
  display: flex; align-items: center; gap: 14px;
  background: linear-gradient(135deg, #2b2b33, #43434d);
  border-radius: var(--radius-lg); padding: 20px 16px; color: #fff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.18);
}
.status-card.active { background: linear-gradient(135deg, #d6a441, #f0c75e); }
.status-icon {
  width: 56px; height: 56px; border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}
.status-info { flex: 1; }
.status-title { font-size: 18px; font-weight: 700; display: flex; align-items: center; gap: 8px; }
.status-detail { font-size: 13px; opacity: 0.9; margin-top: 6px; }
.section { margin-top: 12px; box-shadow: var(--shadow-card); }
.benefit { display: flex; gap: 14px; padding: 12px 4px; border-bottom: 1px solid #f5f5f5; }
.benefit:last-child { border-bottom: none; }
.benefit-text { flex: 1; }
.benefit-title { font-size: 15px; font-weight: 600; }
.benefit-desc { font-size: 13px; color: #888; margin-top: 2px; }
.plan-list { display: flex; gap: 12px; }
.plan-card {
  position: relative; flex: 1; padding: 22px 14px 16px; text-align: center;
  border: 1px solid #eee; border-radius: 14px; background: #fff;
}
.plan-card.recommend { border-color: var(--brand); box-shadow: 0 4px 14px rgba(255, 115, 21, 0.16); }
.plan-tag { position: absolute; top: 0; right: 12px; font-size: 12px; color: #fff; background: var(--brand); border-radius: 0 0 8px 8px; padding: 2px 8px; }
.plan-name { font-size: 16px; font-weight: 600; }
.plan-desc { font-size: 12px; color: #999; margin-top: 4px; }
.plan-price { font-size: 22px; font-weight: 700; color: var(--brand); margin: 12px 0 14px; }
.plan-note { font-size: 12px; color: #999; font-weight: 400; }
.plan-btn { width: 100%; }
</style>