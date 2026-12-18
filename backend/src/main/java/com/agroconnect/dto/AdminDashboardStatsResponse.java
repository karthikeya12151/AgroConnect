
package com.agroconnect.dto;

public record AdminDashboardStatsResponse(

        long totalUsers,

        long totalFarmers,

        long totalBuyers,

        long totalAdmins,

        long enabledUsers,

        long disabledUsers,

        long totalProducts,

        long availableProducts,

        long outOfStockProducts,

        long totalOrders,

        long pendingOrders,

        long completedOrders

) {
}
