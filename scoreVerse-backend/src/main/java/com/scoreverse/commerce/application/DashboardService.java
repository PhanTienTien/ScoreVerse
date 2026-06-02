package com.scoreverse.commerce.application;

import com.scoreverse.commerce.api.dto.DashboardStatsResponse;
import com.scoreverse.commerce.api.dto.DashboardStatsResponse.MonthlyRevenue;
import com.scoreverse.commerce.api.dto.DashboardStatsResponse.TopProduct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats() {
        return new DashboardStatsResponse(
                countPublishedProducts(),
                countPaidOrders(),
                totalProductRevenue(),
                totalSubscriptionRevenue(),
                monthlyRevenue(),
                topSellingProducts(),
                topViewedProducts()
        );
    }

    private long countPublishedProducts() {
        Object r = em.createNativeQuery(
                "SELECT COUNT(*) FROM products WHERE status = 'PUBLISHED'")
                .getSingleResult();
        return toLong(r);
    }

    private long countPaidOrders() {
        Object r = em.createNativeQuery(
                "SELECT COUNT(*) FROM orders WHERE status = 'PAID'")
                .getSingleResult();
        return toLong(r);
    }

    private long totalProductRevenue() {
        Object r = em.createNativeQuery(
                "SELECT COALESCE(SUM(total_amount), 0) FROM orders " +
                "WHERE status = 'PAID' AND order_type = 'PURCHASE'")
                .getSingleResult();
        return toLong(r);
    }

    private long totalSubscriptionRevenue() {
        Object r = em.createNativeQuery(
                "SELECT COALESCE(SUM(total_amount), 0) FROM orders " +
                "WHERE status = 'PAID' AND order_type = 'SUBSCRIPTION'")
                .getSingleResult();
        return toLong(r);
    }

    @SuppressWarnings("unchecked")
    private List<MonthlyRevenue> monthlyRevenue() {
        List<Object[]> rows = em.createNativeQuery(
                "SELECT " +
                "  TO_CHAR(DATE_TRUNC('month', created_at), 'YYYY-MM') AS month, " +
                "  COUNT(CASE WHEN order_type = 'PURCHASE' THEN 1 END) AS purchase_count, " +
                "  COALESCE(SUM(CASE WHEN order_type = 'PURCHASE' THEN total_amount ELSE 0 END), 0) AS product_revenue, " +
                "  COALESCE(SUM(CASE WHEN order_type = 'SUBSCRIPTION' THEN total_amount ELSE 0 END), 0) AS sub_revenue " +
                "FROM orders " +
                "WHERE status = 'PAID' " +
                "  AND created_at >= DATE_TRUNC('month', NOW()) - INTERVAL '11 months' " +
                "GROUP BY DATE_TRUNC('month', created_at) " +
                "ORDER BY DATE_TRUNC('month', created_at) ASC")
                .getResultList();

        List<MonthlyRevenue> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(new MonthlyRevenue(
                    String.valueOf(row[0]),
                    toLong(row[1]),
                    toLong(row[2]),
                    toLong(row[3])
            ));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<TopProduct> topSellingProducts() {
        List<Object[]> rows = em.createNativeQuery(
                "SELECT " +
                "  oi.product_title, " +
                "  oi.product_slug, " +
                "  SUM(oi.quantity) AS total_sold, " +
                "  SUM(oi.unit_price * oi.quantity) AS total_revenue " +
                "FROM order_items oi " +
                "JOIN orders o ON o.id = oi.order_id " +
                "WHERE o.status = 'PAID' " +
                "  AND oi.line_type = 'VARIANT' " +
                "  AND oi.product_title IS NOT NULL " +
                "GROUP BY oi.product_title, oi.product_slug " +
                "ORDER BY total_sold DESC, total_revenue DESC " +
                "LIMIT 5")
                .getResultList();

        List<TopProduct> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(new TopProduct(
                    String.valueOf(row[0]),
                    row[1] != null ? String.valueOf(row[1]) : "",
                    toLong(row[2]),
                    toLong(row[3])
            ));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<TopProduct> topViewedProducts() {
        List<Object[]> rows = em.createNativeQuery(
                "SELECT " +
                "  p.title, " +
                "  p.slug, " +
                "  COUNT(pve.id) AS view_count " +
                "FROM products p " +
                "LEFT JOIN product_view_events pve ON pve.product_id = p.id " +
                "WHERE p.status = 'PUBLISHED' " +
                "GROUP BY p.id, p.title, p.slug " +
                "ORDER BY view_count DESC, p.title ASC " +
                "LIMIT 5")
                .getResultList();

        List<TopProduct> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(new TopProduct(
                    String.valueOf(row[0]),
                    String.valueOf(row[1]),
                    toLong(row[2]),
                    null
            ));
        }
        return result;
    }

    private static long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Long l) return l;
        if (o instanceof BigInteger bi) return bi.longValue();
        if (o instanceof BigDecimal bd) return bd.longValue();
        if (o instanceof Number n) return n.longValue();
        return 0L;
    }
}
