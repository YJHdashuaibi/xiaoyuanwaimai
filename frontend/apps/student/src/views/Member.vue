<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { memberApi, fenToYuanNum } from '@xywm/shared'

/**
 * 会员中心（B-10 会员服务）
 * 介绍会员用处：会员专享券（跨店展示）与订单优先配送；选择月卡/年卡开通
 */
const router = useRouter()
const member = ref(null)
const coupons = ref([])
const couponLoading = ref(false)
const loading = ref(false)
const opening = ref(false)

const fetchMember = async () => {
  try {
    member.value = await memberApi.getMyMember()
  } catch (e) { /* 拦截器已提示 */ }
}

const fetchCoupons = async () => {
  couponLoading.value = true
  try {
    coupons.value = await memberApi.getMemberCoupons()
  } catch (e) { /* 拦截器已提示 */ } finally {
    couponLoading.value = false
  }
}

onMounted(() => {
  fetchMember()
  fetchCoupons()
})

const goShop = (shopId) => {
  if (shopId) {
    router.push({ path: `/shop/${shopId}` })
  }
}

const fmtValidity = (c) => {
  if (!c.startTime || !c.endTime) return '不限使用时间'
  return `${String(c.startTime).slice(5, 10)} ~ ${String(c.endTime).slice(5, 10)}`
}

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

      <!-- 会员用处介绍 -->
      <el-card class="section" shadow="never">
        <template #header><span>成为会员，能为你做什么</span></template>
        <div class="why-item">
          <div class="why-index">01</div>
          <div class="why-text">
            <div class="why-title">每月省下更多外卖开支</div>
            <div class="why-desc">多店铺会员专享满减券持续上新，叠加下单立省，吃得更好</div>
          </div>
        </div>
        <div class="why-item">
          <div class="why-index">02</div>
          <div class="why-text">
            <div class="why-title">高峰时段不再等</div>
            <div class="why-desc">订单优先配送，商家优先出餐，比别人更快吃上热乎饭</div>
          </div>
        </div>
        <div class="why-item">
          <div class="why-index">03</div>
          <div class="why-text">
            <div class="why-title">一次开通，全平台通用</div>
            <div class="why-desc">会员权益覆盖全校所有合作商家，无须单独办理</div>
          </div>
        </div>
        <div class="why-item">
          <div class="why-index">04</div>
          <div class="why-text">
            <div class="why-title">专属客服与售后保障</div>
            <div class="why-desc">会员订单享有优先售后处理，问题更快解决</div>
          </div>
        </div>
      </el-card>

      <!-- 会员专享优惠券 -->
      <el-card class="section" shadow="never">
        <template #header>
          <span class="coupon-header">
            会员专享优惠券
            <el-tag size="small" type="warning" effect="dark">开通即享</el-tag>
          </span>
        </template>
        <div v-loading="couponLoading" class="coupon-list">
          <div
            v-for="c in coupons"
            :key="c.id"
            class="coupon-card"
            @click="goShop(c.shopId)"
          >
            <div class="coupon-left">
              <span class="coupon-discount">¥{{ fenToYuanNum(c.discount) }}</span>
              <span class="coupon-threshold">满 ¥{{ fenToYuanNum(c.threshold) }} 可用</span>
            </div>
            <div class="coupon-right">
              <div class="coupon-name-row">
                <div class="coupon-name">{{ c.name }}</div>
                <el-tag size="small" type="warning" effect="dark">会员专享</el-tag>
              </div>
              <div class="coupon-shop">{{ c.shopName }} · {{ fmtValidity(c) }}</div>
            </div>
          </div>
          <el-empty
            v-if="!couponLoading && coupons.length === 0"
            description="暂无会员专享券，快去开通吧"
            :image-size="72"
          />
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
.why-item { display: flex; gap: 12px; padding: 12px 4px; border-bottom: 1px solid #f5f5f5; }
.why-item:last-child { border-bottom: none; }
.why-index {
  width: 28px; height: 28px; border-radius: 8px; flex-shrink: 0;
  background: linear-gradient(135deg, var(--brand), #ff9a4d);
  color: #fff; font-size: 13px; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.why-title { font-size: 15px; font-weight: 600; }
.why-desc { font-size: 13px; color: #888; margin-top: 2px; }
.coupon-header { display: inline-flex; align-items: center; gap: 8px; }
.coupon-list { min-height: 80px; }
.coupon-card {
  display: flex; align-items: stretch; overflow: hidden;
  border: 1px solid #ffd9b3; border-radius: 12px; background: #fff;
  margin-bottom: 10px; cursor: pointer; box-shadow: 0 2px 8px rgba(255, 115, 21, 0.08);
}
.coupon-card:last-child { margin-bottom: 0; }
.coupon-left {
  width: 100px; flex-shrink: 0; text-align: center; padding: 14px 6px;
  background: linear-gradient(135deg, var(--brand), #ff9a4d); color: #fff;
  display: flex; flex-direction: column; justify-content: center;
}
.coupon-discount { font-size: 20px; font-weight: 700; line-height: 1.1; }
.coupon-threshold { font-size: 11px; opacity: 0.92; margin-top: 4px; }
.coupon-right { flex: 1; padding: 12px 12px; display: flex; flex-direction: column; justify-content: center; }
.coupon-name-row { display: flex; align-items: center; gap: 8px; }
.coupon-name { font-size: 14px; font-weight: 600; color: #333; }
.coupon-shop { font-size: 12px; color: #999; margin-top: 4px; }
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