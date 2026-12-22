package com.example.xiaoyuanwaimai.review.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 商家评价列表项 VO（接口设计文档 §4.12 GET /api/review/shop/{id} 响应）
 * 昵称一律脱敏（NFR-07，示例「阿**」）
 */
@Data
@Builder
public class ShopReviewListVO {

    private Long id;

    /** 评价人昵称（脱敏） */
    private String userNickname;

    private Integer rating;

    private String content;

    private String createTime;
}