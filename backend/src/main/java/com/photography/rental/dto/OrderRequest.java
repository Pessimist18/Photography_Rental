package com.photography.rental.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderRequest {

    /** 租赁开始时间 */
    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    /** 租赁结束时间 */
    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;

    /** 订单备注 */
    private String remark;

    /** 订单项列表：每个器材 + 数量 */
    @NotEmpty(message = "请至少添加一件器材")
    private List<OrderItemRequest> items;

    @Data
    public static class OrderItemRequest {
        @NotNull(message = "器材ID不能为空")
        private Long equipmentId;
        private Integer quantity = 1;
    }
}