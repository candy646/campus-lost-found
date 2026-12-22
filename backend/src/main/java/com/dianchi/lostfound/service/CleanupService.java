package com.dianchi.lostfound.service;

import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.entity.Notification;
import com.dianchi.lostfound.repository.ClaimRepository;
import com.dianchi.lostfound.repository.FavoriteRepository;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.MessageRepository;
import com.dianchi.lostfound.repository.ReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 违规信息保留期清理：被下架（REJECTED）的信息在后台保留 7 天，
 * 供发布者查看理由、修改后重新提交；超过保留期后自动从平台清除。
 */
@Service
public class CleanupService {

    private static final Logger log = LoggerFactory.getLogger(CleanupService.class);

    /** 下架信息保留天数，与前端「下架满 7 天自动清理」提示保持一致 */
    public static final int RETAIN_DAYS = 7;

    private final ItemRepository itemRepository;
    private final MessageRepository messageRepository;
    private final ClaimRepository claimRepository;
    private final FavoriteRepository favoriteRepository;
    private final ReportRepository reportRepository;
    private final NotificationService notificationService;

    public CleanupService(ItemRepository itemRepository, MessageRepository messageRepository,
                          ClaimRepository claimRepository, FavoriteRepository favoriteRepository,
                          ReportRepository reportRepository, NotificationService notificationService) {
        this.itemRepository = itemRepository;
        this.messageRepository = messageRepository;
        this.claimRepository = claimRepository;
        this.favoriteRepository = favoriteRepository;
        this.reportRepository = reportRepository;
        this.notificationService = notificationService;
    }

    /** 每天凌晨 3 点清理已过保留期的下架信息 */
    @Scheduled(cron = "0 0 3 * * ?")
    @Transactional
    public void cleanExpiredRejectedItems() {
        int cleaned = purgeExpired();
        if (cleaned > 0) {
            log.info("已自动清理 {} 条下架超过 {} 天的信息", cleaned, RETAIN_DAYS);
        }
    }

    /** 执行清理，返回清理条数（同时供管理员手动触发） */
    @Transactional
    public int purgeExpired() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(RETAIN_DAYS);
        List<Item> expired = itemRepository.findByStatusAndAuditAtBefore(Item.STATUS_REJECTED, deadline);
        for (Item item : expired) {
            Long itemId = item.getId();
            Long ownerId = item.getUser() == null ? null : item.getUser().getId();
            messageRepository.deleteByItemId(itemId);
            claimRepository.deleteByItemId(itemId);
            favoriteRepository.deleteByItemId(itemId);
            reportRepository.deleteByItemId(itemId);
            itemRepository.delete(item);
            notificationService.notify(ownerId, Notification.TYPE_AUDIT, "信息已自动清理",
                    "「" + item.getTitle() + "」下架已满 " + RETAIN_DAYS + " 天，平台已自动清除该信息。如仍需要，请重新发布并等待审核。",
                    "/publish");
        }
        return expired.size();
    }
}
