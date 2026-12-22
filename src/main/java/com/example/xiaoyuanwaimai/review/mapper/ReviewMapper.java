package com.example.xiaoyuanwaimai.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.review.entity.Review;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

/**
 * 评价 Mapper（M08）
 */
public interface ReviewMapper extends BaseMapper<Review> {

    /** 本店平均评分（冗余聚合维护用的源头统计，数据库设计文档 §5.6 overall_rating） */
    @Select("SELECT COALESCE(ROUND(AVG(rating), 1), 5.0) FROM review "
            + "WHERE shop_id = #{shopId} AND deleted = 0")
    BigDecimal selectAvgRatingByShopId(@Param("shopId") Long shopId);
}