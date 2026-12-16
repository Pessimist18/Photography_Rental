package com.photography.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.photography.rental.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("SELECT * FROM `order` WHERE id = #{id} FOR UPDATE")
    Order selectByIdForUpdate(@Param("id") Long id);

    /**
     * 订单列表分页：按首个明细的资源类型（器材→摄影师→化妆师）再按资源名称排序，
     * 同类型同名称时按订单 id 倒序保持稳定。
     */
    @Select("""
            <script>
            SELECT o.* FROM `order` o
            <where>
                <if test="userId != null">AND o.user_id = #{userId}</if>
                <if test="status != null and status != ''">AND o.status = #{status}</if>
            </where>
            ORDER BY
                COALESCE((
                    SELECT CASE oi.resource_type
                        WHEN 'EQUIPMENT' THEN 1
                        WHEN 'PHOTOGRAPHER' THEN 2
                        WHEN 'MAKEUP_ARTIST' THEN 3
                        ELSE 4
                    END
                    FROM order_item oi
                    WHERE oi.order_id = o.id
                    ORDER BY oi.id ASC
                    LIMIT 1
                ), 99) ASC,
                COALESCE((
                    SELECT COALESCE(NULLIF(oi.resource_name, ''), NULLIF(oi.equipment_name, ''), '')
                    FROM order_item oi
                    WHERE oi.order_id = o.id
                    ORDER BY oi.id ASC
                    LIMIT 1
                ), '') ASC,
                o.id DESC
            </script>
            """)
    IPage<Order> selectOrderPage(Page<Order> page,
                                 @Param("userId") Long userId,
                                 @Param("status") String status);

    @Update("UPDATE `order` SET status = #{nextStatus}, updated_at = CURRENT_TIMESTAMP "
            + "WHERE id = #{id} AND status = #{expectedStatus}")
    int updateStatusIfCurrent(
            @Param("id") Long id,
            @Param("expectedStatus") String expectedStatus,
            @Param("nextStatus") String nextStatus
    );

    @Select("SELECT id FROM `order` "
            + "WHERE status = #{status} AND start_time <= #{now} ORDER BY id ASC")
    List<Long> selectIdsByStatusAndStartTimeAtOrBefore(
            @Param("status") String status,
            @Param("now") LocalDateTime now
    );

    @Select("SELECT id FROM `order` "
            + "WHERE status = #{status} AND end_time < #{now} ORDER BY id ASC")
    List<Long> selectIdsByStatusAndEndTimeBefore(
            @Param("status") String status,
            @Param("now") LocalDateTime now
    );

    /**
     * Order rent revenue recognizes the non-refundable rental portion only.
     * Deposit is excluded; current schema still has no cash receipt/refund ledger.
     */
    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') as date, " +
            "SUM(total_amount - COALESCE(discount_amount, 0)) as revenue " +
            "FROM `order` " +
            "WHERE created_at >= DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "AND status = 'COMPLETED' " +
            "GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d') " +
            "ORDER BY date ASC")
    List<Map<String, Object>> selectRevenueTrend(int days);

    /** 订单状态分布 */
    @Select("SELECT status, COUNT(*) as count FROM `order` GROUP BY status")
    List<Map<String, Object>> selectStatusDistribution();
}
