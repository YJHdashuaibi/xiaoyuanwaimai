package com.example.xiaoyuanwaimai.coupon.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.xiaoyuanwaimai.common.constant.StatusConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.coupon.dto.CouponForm;
import com.example.xiaoyuanwaimai.coupon.entity.Coupon;
import com.example.xiaoyuanwaimai.coupon.mapper.CouponMapper;
import com.example.xiaoyuanwaimai.coupon.service.CouponService;
import com.example.xiaoyuanwaimai.coupon.vo.CouponVO;
import com.example.xiaoyuanwaimai.shop.entity.Shop;
import com.example.xiaoyuanwaimai.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 优惠券服务实现（B-05）
 * 身份一律按经营者账号 → shop.id 定位本店数据，禁止越权（AC-10）
 */
@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    private final CouponMapper couponMapper;
    private final ShopMapper shopMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponVO createCoupon(Long merchantUserId, CouponForm form) {
        Shop shop = requireShop(merchantUserId);
        validateRange(form);
        Coupon coupon = new Coupon();
        coupon.setShopId(shop.getId());
        coupon.setName(form.getName());
        coupon.setThreshold(form.getThreshold());
        coupon.setDiscount(form.getDiscount());
        // B-10：memberOnly 1=会员专享券 0=普通券，空值按普通券处理
        coupon.setMemberOnly(Integer.valueOf(1).equals(form.getMemberOnly()) ? 1 : 0);
        coupon.setStatus(StatusConstant.ENABLED);
        coupon.setStartTime(form.getStartTime());
        coupon.setEndTime(form.getEndTime());
        couponMapper.insert(coupon);
        return toVO(coupon);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponVO> listMyCoupons(Long merchantUserId) {
        Shop shop = requireShop(merchantUserId);
        return couponMapper.selectList(new LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getShopId, shop.getId())
                        .orderByDesc(Coupon::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponVO switchStatus(Long merchantUserId, Long couponId, Integer status) {
        Coupon coupon = requireOwnCoupon(merchantUserId, couponId);
        if (!StatusConstant.ENABLED.equals(status) && !StatusConstant.DISABLED.equals(status)) {
            throw new BizException(ResultCode.BAD_REQUEST, "优惠券状态非法");
        }
        coupon.setStatus(status);
        couponMapper.updateById(coupon);
        return toVO(coupon);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCoupon(Long merchantUserId, Long couponId) {
        Coupon coupon = requireOwnCoupon(merchantUserId, couponId);
        couponMapper.deleteById(coupon.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponVO> listActiveByShopId(Long shopId) {
        LocalDateTime now = LocalDateTime.now();
        return couponMapper.selectList(new LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getShopId, shopId)
                        .eq(Coupon::getStatus, StatusConstant.ENABLED)
                        .and(w -> w.isNull(Coupon::getStartTime).or().le(Coupon::getStartTime, now))
                        .and(w -> w.isNull(Coupon::getEndTime).or().ge(Coupon::getEndTime, now))
                        .orderByAsc(Coupon::getThreshold))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponVO> listActiveMemberCoupons() {
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> coupons = couponMapper.selectList(new LambdaQueryWrapper<Coupon>()
                .eq(Coupon::getMemberOnly, 1)
                .eq(Coupon::getStatus, StatusConstant.ENABLED)
                .and(w -> w.isNull(Coupon::getStartTime).or().le(Coupon::getStartTime, now))
                .and(w -> w.isNull(Coupon::getEndTime).or().ge(Coupon::getEndTime, now))
                .orderByAsc(Coupon::getThreshold));
        if (coupons.isEmpty()) {
            return List.of();
        }
        // 批量查出券所属店铺名（会员中心跨店铺展示）
        List<Long> shopIds = coupons.stream().map(Coupon::getShopId).distinct().toList();
        Map<Long, String> shopNames = shopMapper.selectBatchIds(shopIds).stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getName));
        return coupons.stream()
                .map(c -> toVO(c, shopNames.getOrDefault(c.getShopId(), "")))
                .toList();
    }

    /** 校验金额与活动时间区间：优惠额不得超过门槛，结束时间须晚于开始时间；memberOnly 仅允许 0/1 */
    private void validateRange(CouponForm form) {
        if (form.getMemberOnly() != null && !Integer.valueOf(0).equals(form.getMemberOnly())
                && !Integer.valueOf(1).equals(form.getMemberOnly())) {
            throw new BizException(ResultCode.BAD_REQUEST, "memberOnly 仅允许 0 或 1");
        }
        if (form.getDiscount() >= form.getThreshold() && form.getThreshold() > 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "优惠金额不能大于等于使用门槛");
        }
        if (form.getStartTime() != null && form.getEndTime() != null
                && !form.getEndTime().isAfter(form.getStartTime())) {
            throw new BizException(ResultCode.BAD_REQUEST, "活动结束时间必须晚于开始时间");
        }
    }

    /** 按经营者账号定位本店；无店铺记录抛 1201（D-04：一个商家一张店） */
    private Shop requireShop(Long merchantUserId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>()
                .eq(Shop::getMerchantUserId, merchantUserId));
        if (shop == null) {
            throw new BizException(ResultCode.SHOP_NOT_FOUND);
        }
        return shop;
    }

    /** 校验优惠券存在且属于本店（防越权操作他人店铺券） */
    private Coupon requireOwnCoupon(Long merchantUserId, Long couponId) {
        Shop shop = requireShop(merchantUserId);
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || !coupon.getShopId().equals(shop.getId())) {
            throw new BizException(ResultCode.COUPON_NOT_FOUND);
        }
        return coupon;
    }

    private CouponVO toVO(Coupon c) {
        return CouponVO.builder()
                .id(c.getId())
                .shopId(c.getShopId())
                .name(c.getName())
                .threshold(c.getThreshold())
                .discount(c.getDiscount())
                .status(c.getStatus())
                .memberOnly(c.getMemberOnly())
                .startTime(c.getStartTime())
                .endTime(c.getEndTime())
                .createTime(c.getCreateTime())
                .build();
    }

    /** 带店铺名称的 VO（会员中心跨店铺展示用） */
    private CouponVO toVO(Coupon c, String shopName) {
        return CouponVO.builder()
                .id(c.getId())
                .shopId(c.getShopId())
                .shopName(shopName)
                .name(c.getName())
                .threshold(c.getThreshold())
                .discount(c.getDiscount())
                .status(c.getStatus())
                .memberOnly(c.getMemberOnly())
                .startTime(c.getStartTime())
                .endTime(c.getEndTime())
                .createTime(c.getCreateTime())
                .build();
    }
}