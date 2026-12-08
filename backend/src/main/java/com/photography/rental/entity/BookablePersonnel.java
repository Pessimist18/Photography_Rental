package com.photography.rental.entity;

import java.math.BigDecimal;

/**
 * 摄影师、化妆师在预约场景下共享的只读能力。
 */
public interface BookablePersonnel {
    Long getId();

    String getName();

    BigDecimal getDailyPrice();

    BigDecimal getDeposit();

    String getStatus();
}
