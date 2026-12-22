package com.dianchi.lostfound.service;

import com.dianchi.lostfound.dto.StatsVO;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.repository.ClaimRepository;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.MessageRepository;
import com.dianchi.lostfound.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ClaimRepository claimRepository;

    public StatsService(ItemRepository itemRepository, UserRepository userRepository,
                        MessageRepository messageRepository, ClaimRepository claimRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.messageRepository = messageRepository;
        this.claimRepository = claimRepository;
    }

    public StatsVO overview() {        // 首页展示的口径：只统计管理员审核通过（PUBLISHED）的信息
        long published = itemRepository.countByStatus(Item.STATUS_PUBLISHED);
        long total = published;
        long lost = itemRepository.countByTypeAndStatus(Item.TYPE_LOST, Item.STATUS_PUBLISHED);
        long found = itemRepository.countByTypeAndStatus(Item.TYPE_FOUND, Item.STATUS_PUBLISHED);
        long returned = itemRepository.countByStatus(Item.STATUS_RETURNED);
        long pending = itemRepository.countByStatus(Item.STATUS_PENDING);
        long rejected = itemRepository.countByStatus(Item.STATUS_REJECTED);

        List<StatsVO.NameValue> categories = itemRepository.countGroupByCategory().stream()
                .map(row -> new StatsVO.NameValue(String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .toList();

        Map<String, Long> trendMap = new LinkedHashMap<>();
        DateTimeFormatter keyFormatter = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 6; i >= 0; i--) {
            trendMap.put(LocalDate.now().minusDays(i).format(keyFormatter), 0L);
        }
        LocalDate startDate = LocalDate.now().minusDays(6);
        List<Item> recent = itemRepository.findByCreatedAtGreaterThanEqual(startDate.atStartOfDay());
        for (Item item : recent) {
            if (item.getCreatedAt() == null) {
                continue;
            }
            String key = item.getCreatedAt().toLocalDate().format(keyFormatter);
            trendMap.computeIfPresent(key, (k, v) -> v + 1);
        }
        List<StatsVO.NameValue> trend = trendMap.entrySet().stream()
                .map(e -> new StatsVO.NameValue(e.getKey(), e.getValue()))
                .toList();

        List<StatsVO.NameValue> statusStats = List.of(
                new StatsVO.NameValue("待审核", pending),
                new StatsVO.NameValue("已发布", published),
                new StatsVO.NameValue("已归还", returned),
                new StatsVO.NameValue("已驳回", rejected)
        );

        long pendingMessages = messageRepository.countByStatus(com.dianchi.lostfound.entity.Message.STATUS_PENDING);

        return new StatsVO(total, lost, found, returned, pending,
                userRepository.count(), pendingMessages, categories, trend, statusStats);
    }

    /** 管理后台基础数据统计：认领成功率、审核时效、高发地点与高发时段 */
    public com.dianchi.lostfound.dto.AdminStatsVO adminExtra() {
        List<Item> all = itemRepository.findAll();

        long claimTotal = claimRepository.count();
        long claimApproved = claimRepository.countByStatus("APPROVED");
        double claimRate = claimTotal == 0 ? 0 : Math.round(claimApproved * 1000.0 / claimTotal) / 10.0;

        // 审核时效：已审核信息的“提交 → 审核”平均小时数
        double totalHours = 0;
        long auditedCount = 0;
        for (Item item : all) {
            if (item.getCreatedAt() != null && item.getAuditAt() != null) {
                totalHours += java.time.Duration.between(item.getCreatedAt(), item.getAuditAt()).toMinutes() / 60.0;
                auditedCount++;
            }
        }
        double avgAuditHours = auditedCount == 0 ? 0 : Math.round(totalHours / auditedCount * 10) / 10.0;

        // 在库物品：招领信息仍处于已发布、尚未归还的，视作还在保管中
        long storageCount = all.stream()
                .filter(i -> Item.TYPE_FOUND.equals(i.getType()) && Item.STATUS_PUBLISHED.equals(i.getStatus()))
                .count();
        long returnedCount = all.stream().filter(i -> Item.STATUS_RETURNED.equals(i.getStatus())).count();

        // 高发地点 Top5
        Map<String, Long> locationMap = new LinkedHashMap<>();
        for (Item item : all) {
            if (item.getLocation() == null || item.getLocation().isBlank()) {
                continue;
            }
            locationMap.merge(item.getLocation().trim(), 1L, Long::sum);
        }
        List<StatsVO.NameValue> topLocations = locationMap.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(5)
                .map(e -> new StatsVO.NameValue(e.getKey(), e.getValue()))
                .toList();

        // 高发时段：按丢失/拾获时间划分 4 个时段
        Map<String, Long> hourMap = new LinkedHashMap<>();
        hourMap.put("早晨 6-9", 0L);
        hourMap.put("上午 9-12", 0L);
        hourMap.put("下午 12-18", 0L);
        hourMap.put("夜间 18-24", 0L);
        for (Item item : all) {
            if (item.getHappenTime() == null) {
                continue;
            }
            int hour = item.getHappenTime().getHour();
            String key = hour < 6 ? "夜间 18-24"
                    : hour < 9 ? "早晨 6-9"
                    : hour < 12 ? "上午 9-12"
                    : hour < 18 ? "下午 12-18"
                    : "夜间 18-24";
            hourMap.merge(key, 1L, Long::sum);
        }
        List<StatsVO.NameValue> hourStats = hourMap.entrySet().stream()
                .map(e -> new StatsVO.NameValue(e.getKey(), e.getValue()))
                .toList();

        return new com.dianchi.lostfound.dto.AdminStatsVO(claimTotal, claimApproved, claimRate,
                avgAuditHours, storageCount, returnedCount, topLocations, hourStats);
    }
}
