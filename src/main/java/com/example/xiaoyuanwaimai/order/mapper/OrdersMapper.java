package com.example.xiaoyuanwaimai.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.order.entity.Orders;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 订单 Mapper（M06/M07）
 */
public interface OrdersMapper extends BaseMapper<Orders> {

    /**
     * 乐观锁 + 状态机前置校验的原子状态流转（D-08，NFR-10）：
     * 仅当订单仍处于 fromStatus 且 version 未变时更新，返回更新行数（0=冲突或状态前置不满足）
     */
    @Update("UPDATE orders SET status = #{toStatus}, version = version + 1, update_time = NOW() "
            + "WHERE id = #{id} AND status = #{fromStatus} AND version = #{version}")
    int compareAndSetStatus(@Param("id") Long id,
                            @Param("fromStatus") String fromStatus,
                            @Param("toStatus") String toStatus,
                            @Param("version") Integer version);

    /** 本店今日营业额（分）：今日创建的订单 total_amount 合计（接口设计文档 §4.11 统计，FR-07-06） */
    @Select("SELECT COALESCE(SUM(total_amount), 0) FROM orders "
            + "WHERE shop_id = #{shopId} AND create_time >= #{beginTime}")
    Long sumTodayAmount(@Param("shopId") Long shopId, @Param("beginTime") LocalDateTime beginTime);

    /** 本店今日售出份数：今日创建的订单明细 quantity 合计（FR-07-06） */
    @Select("SELECT COALESCE(SUM(oi.quantity), 0) FROM order_item oi "
            + "JOIN orders o ON oi.order_id = o.id "
            + "WHERE o.shop_id = #{shopId} AND o.create_time >= #{beginTime}")
    Long sumTodaySales(@Param("shopId") Long shopId, @Param("beginTime") LocalDateTime beginTime);

    /** 平台今日交易额（分）：今日创建的订单 total_amount 合计（FR-09-04 平台运营总览，接口清单 65） */
    @Select("SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE create_time >= #{beginTime}")
    Long sumAllTodayAmount(@Param("beginTime") LocalDateTime beginTime);
}