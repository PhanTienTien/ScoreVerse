package com.scoreverse.commerce.api.dto;

import java.util.List;

public record DashboardStatsResponse(
        long totalPublishedProducts,
        long totalPaidOrders,
        long totalProductRevenue,
        long totalSubscriptionRevenue,
        List<MonthlyRevenue> monthlyRevenue,
        List<TopProduct> topSellingProducts,
        List<TopProduct> topViewedProducts
) {
    public record MonthlyRevenue(
            String month,
            long purchaseCount,
            long productRevenue,
            long subscriptionRevenue
    ) {}

    public record TopProduct(
            String title,
            String slug,
            long count,
            Long revenue
    ) {}
}
