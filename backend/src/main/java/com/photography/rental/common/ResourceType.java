package com.photography.rental.common;

/**
 * 可预约资源类型。资源 ID 只在相同类型内比较，避免不同表的主键互相干扰。
 */
public enum ResourceType {
    EQUIPMENT,
    PHOTOGRAPHER,
    MAKEUP_ARTIST
}
