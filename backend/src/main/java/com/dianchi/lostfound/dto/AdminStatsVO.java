package com.dianchi.lostfound.dto;

import java.util.List;

/**
 * 管理后台「基础数据统计」：认领成功率、处理时效、高发地点与时段，
 * 用于向学校汇报和优化巡查安排。
 */
public record AdminStatsVO(
        long claimTotal,
        long claimApproved,
        double claimRate,
        double avgAuditHours,
        long storageCount,
        long returnedCount,
        List<StatsVO.NameValue> topLocations,
        List<StatsVO.NameValue> hourStats
) {
}
