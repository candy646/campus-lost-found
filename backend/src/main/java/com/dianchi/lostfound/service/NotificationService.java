package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.NotificationVO;
import com.dianchi.lostfound.entity.Notification;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.NotificationRepository;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内通知：所有需要用户“回来看看”的事件都写一条通知，
 * 例如审核结果、留言审核结果、认领申请与核验结果、管理员待办。
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    /** 给单个用户发通知；接收人不存在时静默跳过，不影响主业务 */
    @Transactional
    public void notify(Long userId, String type, String title, String content, String link) {
        if (userId == null) {
            return;
        }
        userRepository.findById(userId).ifPresent(user -> {
            Notification n = new Notification();
            n.setUser(user);
            n.setType(type);
            n.setTitle(title);
            n.setContent(content);
            n.setLink(link);
            n.setRead(false);
            n.setCreatedAt(LocalDateTime.now());
            notificationRepository.save(n);
        });
    }

    /** 给全部管理员发通知（例如有新的待审核信息） */
    @Transactional
    public void notifyAdmins(String type, String title, String content, String link) {
        List<User> admins = userRepository.findByRole("ADMIN");
        for (User admin : admins) {
            notify(admin.getId(), type, title, content, link);
        }
    }

    @Transactional(readOnly = true)
    public PageResult<NotificationVO> page(LoginUser loginUser, int page, int size) {
        Page<Notification> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                loginUser.id(),
                PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), 50)));
        List<NotificationVO> list = result.getContent().stream().map(NotificationVO::from).toList();
        return new PageResult<>(list, result.getTotalElements(), Math.max(page, 1), Math.max(size, 1));
    }

    @Transactional(readOnly = true)
    public long unreadCount(LoginUser loginUser) {
        return notificationRepository.countByUserIdAndReadFalse(loginUser.id());
    }

    @Transactional
    public void markRead(LoginUser loginUser, Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("通知不存在"));
        if (n.getUser() == null || !n.getUser().getId().equals(loginUser.id())) {
            throw new BusinessException(403, "只能操作自己的通知");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    /** 全部标记已读 */
    @Transactional
    public void markAllRead(LoginUser loginUser) {
        Page<Notification> page = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                loginUser.id(), PageRequest.of(0, 500));
        page.getContent().stream()
                .filter(n -> n.getRead() == null || !n.getRead())
                .forEach(n -> n.setRead(true));
        notificationRepository.saveAll(page.getContent());
    }
}
