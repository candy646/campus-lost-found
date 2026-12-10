package com.dianchi.lostfound.service;

import com.dianchi.lostfound.dto.StatsVO;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.repository.ItemRepository;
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

    public StatsService(ItemRepository itemRepository, UserRepository userRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    public StatsVO overview() {
        // 首页展示的口径：只统计管理员审核通过（PUBLISHED）的信息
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

        return new StatsVO(total, lost, found, returned, pending,
                userRepository.count(), categories, trend, statusStats);
    }
}
