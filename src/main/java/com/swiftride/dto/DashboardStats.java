package com.swiftride.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {
    private long totalBookings;
    private double totalRevenue;
    private long totalRoutes;
    private long totalBuses;
    
    // Charts data
    private List<Map<String, Object>> bookingsTrend;
    private List<Map<String, Object>> routePopularity;
    private List<Map<String, Object>> revenueTrend;
}
