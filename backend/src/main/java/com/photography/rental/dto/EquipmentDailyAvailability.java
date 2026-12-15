package com.photography.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 器材逐日可用量：date 为 yyyy-MM-dd，status 取值 AVAILABLE / PARTIAL / UNAVAILABLE。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentDailyAvailability {

    private String date;

    private int capacity;

    private int available;

    private String status;
}
