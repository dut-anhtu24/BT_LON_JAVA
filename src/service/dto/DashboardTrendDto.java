package service.dto;

import java.util.List;

public record DashboardTrendDto(
    double avgScore,
    List<String> topAlgorithms,
    double aiUsageRatio,
    String topPlatform
) {
}
