
package com.agroconnect.dto;

public record AdminDashboardResponse(
        long totalUsers,
        long totalFarmers,
        long totalBuyers,
        long totalProducts,
        long availableProducts,
        long totalOrders,
        long pendingOrders,
        long completedOrders
) {
}
