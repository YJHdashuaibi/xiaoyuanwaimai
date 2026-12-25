package com.example.xiaoyuanwaimai.coupon.service;

import com.example.xiaoyuanwaimai.coupon.dto.CouponForm;
import com.example.xiaoyuanwaimai.coupon.vo.CouponVO;

import java.util.List;

/**
 * 优惠券服务（B-05 满减/优惠券）
 * 商家发布/管理本店满减券；学生端按店铺查询生效中券
 */
public interface CouponService {

    /** 商家：发布满减券（金额单位：分） */
    CouponVO createCoupon(Long merchantUserId, CouponForm form);

    /** 商家：本店优惠券列表（按创建时间倒序） */
    List<CouponVO> listMyCoupons(Long merchantUserId);

    /** 商家：停用/启用券（status 1↔0） */
    CouponVO switchStatus(Long merchantUserId, Long couponId, Integer status);

    /** 商家：删除券（逻辑删除） */
    void deleteCoupon(Long merchantUserId, Long couponId);

    /** 学生端：查询指定店铺生效中且在活动期内的券列表 */
    List<CouponVO> listActiveByShopId(Long shopId);

    /** 学生端会员中心：查询全平台生效中且在活动期内的会员专享券（B-10，含店铺名称） */
    List<CouponVO> listActiveMemberCoupons();
}