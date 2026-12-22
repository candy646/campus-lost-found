package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.MessageAdminVO;
import com.dianchi.lostfound.dto.MessageRequest;
import com.dianchi.lostfound.dto.MessageVO;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.entity.Message;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.MessageRepository;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public MessageService(MessageRepository messageRepository, ItemRepository itemRepository,
                          UserRepository userRepository, NotificationService notificationService) {
        this.messageRepository = messageRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    /**
     * 详情页留言：只展示审核通过（PUBLISHED）的留言；
     * 当前登录用户自己发出、尚在待审核或被驳回的留言也返回，便于本人知道提交状态。
     */
    @Transactional(readOnly = true)
    public List<MessageVO> listByItem(Long itemId, LoginUser loginUser) {
        List<Message> published = messageRepository
                .findByItemIdAndStatusOrderByCreatedAtAsc(itemId, Message.STATUS_PUBLISHED);
        List<Message> result = new ArrayList<>(published);
        if (loginUser != null) {
            messageRepository.findByItemIdAndFromUserIdOrderByCreatedAtAsc(itemId, loginUser.id()).stream()
                    .filter(m -> !Message.STATUS_PUBLISHED.equals(m.getStatus()))
                    .forEach(result::add);
            result.sort(Comparator.comparing(Message::getCreatedAt,
                    Comparator.nullsLast(Comparator.naturalOrder())));
        }
        return result.stream().map(MessageVO::from).toList();
    }

    @Transactional
    public MessageVO add(LoginUser loginUser, Long itemId, MessageRequest request) {
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("信息不存在"));
        User user = userRepository.findById(loginUser.id()).orElseThrow(() -> new BusinessException("用户不存在"));
        Message message = new Message();
        message.setItem(item);
        message.setFromUser(user);
        message.setContent(request.content().trim());
        message.setCreatedAt(LocalDateTime.now());
        message.setStatus(Message.STATUS_PENDING);
        messageRepository.save(message);

        // 留言需要管理员审核，因此提醒管理员处理；留言人已通过页面提示知道“审核后公开”
        notificationService.notifyAdmins(
                com.dianchi.lostfound.entity.Notification.TYPE_MESSAGE,
                "有新的待审核留言",
                user.getNickname() + " 在「" + item.getTitle() + "」下留言，待审核。",
                "/admin?tab=messages");
        return MessageVO.from(message);
    }

    /** 管理后台：按审核状态分页查询留言（默认查待审核） */
    @Transactional(readOnly = true)
    public PageResult<MessageAdminVO> pageByStatus(String status, int page, int size) {
        String target = (status == null || status.isBlank()) ? Message.STATUS_PENDING : status.toUpperCase();
        Page<Message> result = messageRepository.findByStatusOrderByCreatedAtAsc(
                target, PageRequest.of(Math.max(page, 1) - 1, Math.max(size, 1)));
        List<MessageAdminVO> list = result.getContent().stream().map(MessageAdminVO::from).toList();
        return new PageResult<>(list, result.getTotalElements(), Math.max(page, 1), Math.max(size, 1));
    }

    @Transactional(readOnly = true)
    public long countPending() {
        return messageRepository.countByStatus(Message.STATUS_PENDING);
    }

    /** 管理后台「留言管理」：状态（可空=全部）+ 关键字检索，用于查看全量留言并清理违规内容 */
    @Transactional(readOnly = true)
    public PageResult<MessageAdminVO> pageAdmin(String status, String keyword, int page, int size) {
        String target = (status == null || status.isBlank()) ? null : status.toUpperCase();
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        Page<Message> result = messageRepository.searchAdmin(target, kw,
                PageRequest.of(Math.max(page, 1) - 1, Math.max(size, 1)));
        List<MessageAdminVO> list = result.getContent().stream().map(MessageAdminVO::from).toList();
        return new PageResult<>(list, result.getTotalElements(), Math.max(page, 1), Math.max(size, 1));
    }

    /** 管理员删除任意留言（违规内容直接清除），并通知留言人 */
    @Transactional
    public void adminDelete(LoginUser loginUser, Long messageId) {
        if (!"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只有管理员可以删除留言");
        }
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new BusinessException("留言不存在或已删除"));
        Long fromUserId = message.getFromUser() == null ? null : message.getFromUser().getId();
        String itemTitle = message.getItem() == null ? "" : message.getItem().getTitle();
        messageRepository.delete(message);
        notificationService.notify(fromUserId,
                com.dianchi.lostfound.entity.Notification.TYPE_MESSAGE,
                "留言已被管理员删除",
                "你在「" + itemTitle + "」下的留言因不符合平台规范已被管理员删除。",
                null);
    }

    /** 管理员审核留言：通过 / 驳回，并记录审核人与理由 */
    @Transactional
    public MessageAdminVO review(LoginUser loginUser, Long messageId, String status, String reason) {
        if (!"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只有管理员可以审核留言");
        }
        String target = status == null ? "" : status.toUpperCase();
        if (!Message.STATUS_PUBLISHED.equals(target) && !Message.STATUS_REJECTED.equals(target)) {
            throw new BusinessException("审核结果只能是 PUBLISHED 或 REJECTED");
        }
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new BusinessException("留言不存在或已删除"));
        message.setStatus(target);
        message.setAuditBy(loginUser.username());
        message.setAuditAt(LocalDateTime.now());
        message.setRejectReason(Message.STATUS_REJECTED.equals(target)
                ? (reason == null || reason.isBlank() ? "留言内容不符合平台规范" : reason.trim())
                : null);
        messageRepository.save(message);

        // 审核结果通知留言人：通过后公开可见，驳回需给出理由
        notificationService.notify(
                message.getFromUser() == null ? null : message.getFromUser().getId(),
                com.dianchi.lostfound.entity.Notification.TYPE_MESSAGE,
                Message.STATUS_PUBLISHED.equals(target) ? "留言审核通过" : "留言未通过审核",
                Message.STATUS_PUBLISHED.equals(target)
                        ? "你在「" + (message.getItem() == null ? "" : message.getItem().getTitle()) + "」下的留言已公开显示。"
                        : "你在「" + (message.getItem() == null ? "" : message.getItem().getTitle())
                          + "」下的留言未通过审核，理由：" + message.getRejectReason(),
                message.getItem() == null ? null : "/item/" + message.getItem().getId());

        // 留言公开后提醒信息发布者，避免留言沉在详情页没人看
        if (Message.STATUS_PUBLISHED.equals(target) && message.getItem() != null
                && message.getItem().getUser() != null
                && (message.getFromUser() == null
                    || !message.getFromUser().getId().equals(message.getItem().getUser().getId()))) {
            notificationService.notify(
                    message.getItem().getUser().getId(),
                    com.dianchi.lostfound.entity.Notification.TYPE_MESSAGE,
                    "你的信息有新留言",
                    "「" + message.getItem().getTitle() + "」收到一条新留言："
                            + (message.getContent().length() > 30
                               ? message.getContent().substring(0, 30) + "…" : message.getContent()),
                    "/item/" + message.getItem().getId());
        }
        return MessageAdminVO.from(message);
    }

    /**
     * 删除留言：留言人本人可删除自己的留言，管理员可删除任意留言
     */
    @Transactional
    public void delete(LoginUser loginUser, Long itemId, Long messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new BusinessException("留言不存在或已删除"));
        if (message.getItem() == null || !message.getItem().getId().equals(itemId)) {
            throw new BusinessException("留言与信息不匹配");
        }
        boolean owner = message.getFromUser() != null && message.getFromUser().getId().equals(loginUser.id());
        boolean admin = "ADMIN".equals(loginUser.role());
        if (!owner && !admin) {
            throw new BusinessException(403, "只能删除自己发布的留言");
        }
        messageRepository.delete(message);
    }
}
