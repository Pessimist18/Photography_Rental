package com.photography.rental.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryRequest {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称不能超过50个字符")
    private String name;

    @Size(max = 50, message = "图标名称不能超过50个字符")
    private String icon;

    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort;

    public void setName(String name) {
        this.name = trimToNull(name);
    }

    public void setIcon(String icon) {
        this.icon = trimToNull(icon);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
