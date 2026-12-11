package com.photography.rental.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.photography.rental.common.ResourceType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderRequest {

    /** 租赁开始时间 */
    @NotNull(message = "开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /** 租赁结束时间 */
    @NotNull(message = "结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /** 订单备注 */
    private String remark;

    /** 幂等键：同一次预约意图重试时复用，服务端据此返回同一订单 */
    @Pattern(regexp = "^[0-9a-fA-F]{32}$", message = "幂等键格式不合法")
    private String requestId;

    /** 订单项列表：器材或人员服务 */
    @NotEmpty(message = "请至少添加一个预约条目")
    private List<OrderItemRequest> items;

    @Data
    public static class OrderItemRequest {
        /** 资源类型；旧版器材下单可不传，系统按器材处理 */
        private ResourceType resourceType;

        /** 统一资源ID；未传时可回退使用 equipmentId */
        private Long resourceId;

        /** 兼容旧前端：器材ID */
        private Long equipmentId;

        @Min(value = 1, message = "租赁数量至少为1")
        private Integer quantity = 1;
    }
}
