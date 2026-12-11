package com.photography.rental.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class EquipmentCreateRequest {

    @NotNull(message = "必须选择器材分类")
    private Long categoryId;

    @NotBlank(message = "器材名称不能为空")
    @Size(max = 100, message = "器材名称不能超过100个字符")
    private String name;

    @Size(max = 50, message = "品牌不能超过50个字符")
    private String brand;

    @Size(max = 100, message = "型号不能超过100个字符")
    private String model;

    @Size(max = 5000, message = "描述不能超过5000个字符")
    private String description;

    @NotNull(message = "日租金不能为空")
    @DecimalMin(value = "0.01", message = "日租金必须大于0")
    @Digits(integer = 8, fraction = 2, message = "日租金最多保留2位小数")
    private BigDecimal dailyPrice;

    @NotNull(message = "押金不能为空")
    @DecimalMin(value = "0.00", message = "押金不能为负数")
    @Digits(integer = 8, fraction = 2, message = "押金最多保留2位小数")
    private BigDecimal deposit;

    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;

    @Pattern(regexp = "ON_SALE|OFF_SALE|MAINTENANCE", message = "器材状态不合法")
    private String status;
}
