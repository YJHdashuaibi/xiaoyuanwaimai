package com.example.xiaoyuanwaimai.review.service;

import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.review.dto.SubmitReviewForm;
import com.example.xiaoyuanwaimai.review.vo.ReviewSubmitVO;
import com.example.xiaoyuanwaimai.review.vo.ShopReviewListVO;

/**
 * 评价服务（M08，接口清单 54/55，FR-08-01）
 */
public interface ReviewService {

    /**
     * 提交订单评价：仅已完成订单可评价（1602）、一单一评（1601）、评价后同步店铺 overall_rating 聚合
     */
    ReviewSubmitVO submitReview(Long userId, SubmitReviewForm form);

    /**
     * 商家评价列表（登录用户，昵称脱敏 NFR-07）
     */
    PageResult<ShopReviewListVO> pageShopReview(Long shopId, int page, int size);
}