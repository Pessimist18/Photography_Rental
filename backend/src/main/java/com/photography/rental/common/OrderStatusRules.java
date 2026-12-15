package com.photography.rental.common;

/**
 * Centralized order status transition rules used by every backend entry point.
 */
public final class OrderStatusRules {

    public static final String PENDING = "PENDING";
    public static final String PAID = "PAID";
    public static final String RENTING = "RENTING";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";
    public static final String OVERDUE = "OVERDUE";

    private OrderStatusRules() {
    }

    /**
     * The current project has no payment ledger or refund workflow. User
     * cancellation therefore stays limited to orders that have not been approved.
     */
    public static boolean canUserCancel(String status) {
        return PENDING.equals(status);
    }

    public static boolean canAdminApprove(String status) {
        return PENDING.equals(status);
    }

    public static boolean canAdminReject(String status) {
        return PENDING.equals(status);
    }

    public static boolean canUserComplete(String status) {
        return RENTING.equals(status) || OVERDUE.equals(status);
    }

    /**
     * 管理员强制归还/完成：可直接结束仍在租用或已逾期的订单，
     * 用于用户长期未归还时释放人员与器材档期。
     */
    public static boolean canAdminComplete(String status) {
        return RENTING.equals(status) || OVERDUE.equals(status);
    }

    public static boolean canStartRental(String status) {
        return PAID.equals(status);
    }

    public static boolean canMarkOverdue(String status) {
        return RENTING.equals(status);
    }
}
