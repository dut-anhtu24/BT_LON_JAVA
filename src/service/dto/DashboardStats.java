package service.dto;

public record DashboardStats(
    long totalUsers,
    long totalSubmissions,
    long analyzedSubmissions,
    long runningJobs
) {
}
