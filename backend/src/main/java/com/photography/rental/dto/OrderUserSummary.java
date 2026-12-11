package com.photography.rental.dto;

import lombok.Data;

/**
 * Safe user fields exposed only to administrators in order detail responses.
 */
@Data
public class OrderUserSummary {

    private Long id;

    private String username;

    private String realName;

    private String phone;

    private String email;

    private String role;

    private Integer status;
}
