package com.photography.rental.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusRulesTest {

    @Test
    void userCancellationRequiresPendingWithoutRefundWorkflow() {
        assertThat(OrderStatusRules.canUserCancel("PENDING")).isTrue();
        assertThat(OrderStatusRules.canUserCancel("PAID")).isFalse();
        assertThat(OrderStatusRules.canUserCancel("RENTING")).isFalse();
        assertThat(OrderStatusRules.canUserCancel("COMPLETED")).isFalse();
    }

    @Test
    void terminalAndRentalStatesCannotBeApprovedOrRejectedAgain() {
        for (String status : new String[]{
                "PAID", "RENTING", "COMPLETED", "CANCELLED", "OVERDUE"}) {
            assertThat(OrderStatusRules.canAdminApprove(status)).isFalse();
            assertThat(OrderStatusRules.canAdminReject(status)).isFalse();
        }
        assertThat(OrderStatusRules.canAdminApprove("PENDING")).isTrue();
        assertThat(OrderStatusRules.canAdminReject("PENDING")).isTrue();
    }

    @Test
    void returnAndSchedulerRulesMatchCurrentLifecycle() {
        assertThat(OrderStatusRules.canUserComplete("RENTING")).isTrue();
        assertThat(OrderStatusRules.canUserComplete("OVERDUE")).isTrue();
        assertThat(OrderStatusRules.canUserComplete("PAID")).isFalse();
        assertThat(OrderStatusRules.canStartRental("PAID")).isTrue();
        assertThat(OrderStatusRules.canMarkOverdue("RENTING")).isTrue();
    }

    @Test
    void adminCanForceCompleteRentingAndOverdueOrders() {
        assertThat(OrderStatusRules.canAdminComplete("RENTING")).isTrue();
        assertThat(OrderStatusRules.canAdminComplete("OVERDUE")).isTrue();
        for (String status : new String[]{
                "PENDING", "PAID", "COMPLETED", "CANCELLED"}) {
            assertThat(OrderStatusRules.canAdminComplete(status)).isFalse();
        }
    }
}
