package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.ItemRequest;
import com.dianchi.lostfound.dto.ItemVO;
import com.dianchi.lostfound.entity.Category;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.CategoryRepository;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.CurrentUser;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ItemService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final com.dianchi.lostfound.repository.MessageRepository messageRepository;
    private final com.dianchi.lostfound.repository.ClaimRepository claimRepository;
    private final NotificationService notificationService;
    private final com.dianchi.lostfound.repository.FavoriteRepository favoriteRepository;
    private final com.dianchi.lostfound.repository.ReportRepository reportRepository;

    public ItemService(ItemRepository itemRepository, CategoryRepository categoryRepository,
                       UserRepository userRepository,
                       com.dianchi.lostfound.repository.MessageRepository messageRepository,
                       com.dianchi.lostfound.repository.ClaimRepository claimRepository,
                       NotificationService notificationService,
                       com.dianchi.lostfound.repository.FavoriteRepository favoriteRepository,
                       com.dianchi.lostfound.repository.ReportRepository reportRepository) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.messageRepository = messageRepository;
        this.claimRepository = claimRepository;
        this.notificationService = notificationService;
        this.favoriteRepository = favoriteRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<ItemVO> page(String type, Long categoryId, String status, String keyword, String sort, int page, int size) {
        // 首页/公开列表只展示管理员审核通过（PUBLISHED）的信息；
        // 其他状态（待审核 PENDING / 已驳回 REJECTED）仅管理员可查询
        String effectiveStatus = blankToNull(status);
        if (effectiveStatus == null || (!Item.STATUS_PUBLISHED.equalsIgnoreCase(effectiveStatus) && !CurrentUser.isAdminOrNull())) {
            effectiveStatus = Item.STATUS_PUBLISHED;
        }
        // 排序：默认最新发布；hot 按浏览量（“最多浏览”），浏览量相同再看发布时间
        Sort order = "hot".equalsIgnoreCase(blankToNull(sort))
                ? Sort.by(Sort.Order.desc("viewCount"), Sort.Order.desc("createdAt"))
                : Sort.by(Sort.Direction.DESC, "createdAt");
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50), order);
        Page<Item> result = itemRepository.search(
                blankToNull(type),
                categoryId,
                effectiveStatus,
                blankToNull(keyword),
                pageable);
        List<ItemVO> list = result.getContent().stream().map(ItemVO::from).toList();
        return new PageResult<>(list, result.getTotalElements(), page, size);
    }

    @Transactional(readOnly = true)
    public PageResult<ItemVO> pageMine(LoginUser user, String type, String status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<Item> result = itemRepository.searchMine(user.id(), blankToNull(type), blankToNull(status), pageable);
        List<ItemVO> list = result.getContent().stream().map(ItemVO::from).toList();
        return new PageResult<>(list, result.getTotalElements(), page, size);
    }

    /**
     * 管理后台「全部信息」：不限制状态，可按状态与关键字筛选，含待审核与已驳回记录
     */
    @Transactional(readOnly = true)
    public PageResult<ItemVO> pageAll(String status, String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Item> result = itemRepository.search(null, null, blankToNull(status), blankToNull(keyword), pageable);
        List<ItemVO> list = result.getContent().stream().map(ItemVO::from).toList();
        return new PageResult<>(list, result.getTotalElements(), page, size);
    }

    /**
     * 管理后台审核：通过 / 驳回 / 下架，同时记录审核人、审核时间与驳回理由
     */
    @Transactional
    public ItemVO adminAudit(LoginUser loginUser, Long id, String status, String reason) {
        if (!"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只有管理员可以审核信息");
        }
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在"));
        String target = status == null ? "" : status.toUpperCase();
        if (!Item.STATUS_PUBLISHED.equals(target) && !Item.STATUS_REJECTED.equals(target)) {
            throw new BusinessException("审核结果只能是 PUBLISHED 或 REJECTED");
        }
        // 已物归原主的信息不再流转；已下架（REJECTED）的信息不允许管理员直接恢复上架，
        // 必须由发布者修改后重新提交、重新审核通过才会展示，避免管理员一键复活违规信息
        if (Item.STATUS_PUBLISHED.equals(target) && Item.STATUS_RETURNED.equals(item.getStatus())) {
            throw new BusinessException("已物归原主的信息不能重新通过");
        }
        if (Item.STATUS_PUBLISHED.equals(target) && Item.STATUS_REJECTED.equals(item.getStatus())) {
            throw new BusinessException("已下架的信息不能由管理员直接上架，需发布者修改后重新提交审核");
        }
        // 记录变更前是否已在线（曾通过审核），用于区分“审核驳回”与“已上线后被下架”
        boolean wasOnline = Item.STATUS_PUBLISHED.equals(item.getStatus())
                || Item.STATUS_RETURNED.equals(item.getStatus());

        item.setStatus(target);
        item.setAuditBy(loginUser.username());
        item.setAuditAt(LocalDateTime.now());
        item.setRejectReason(Item.STATUS_REJECTED.equals(target)
                ? (reason == null || reason.isBlank() ? "不符合平台发布规范" : reason.trim())
                : null);
        item.setUpdatedAt(LocalDateTime.now());
        itemRepository.save(item);

        // 审核结果推送给发布者，避免发布者反复刷新等结果
        String notifyTitle;
        String notifyContent;
        if (Item.STATUS_PUBLISHED.equals(target)) {
            notifyTitle = "信息审核通过";
            notifyContent = "「" + item.getTitle() + "」已通过审核，现已展示在首页。";
        } else if (wasOnline) {
            // 已上线的信息被下架：告知理由，并说明只能由发布者修改后重新提交
            notifyTitle = "信息已被下架";
            notifyContent = "「" + item.getTitle() + "」已被管理员下架并从首页移除，理由："
                    + item.getRejectReason()
                    + "。请修改内容后重新提交，审核通过后才会再次展示。";
        } else {
            notifyTitle = "信息被驳回";
            notifyContent = "「" + item.getTitle() + "」未通过审核，理由：" + item.getRejectReason()
                    + "。修改后可重新提交审核。";
        }
        notificationService.notify(
                item.getUser() == null ? null : item.getUser().getId(),
                com.dianchi.lostfound.entity.Notification.TYPE_AUDIT,
                notifyTitle,
                notifyContent,
                "/item/" + item.getId());
        return ItemVO.from(item);
    }

    /** 失物台账登记：录入入库编号、存放位置与出库去向，供保卫处/物业核对 */
    @Transactional
    public ItemVO updateLedger(LoginUser loginUser, Long id, com.dianchi.lostfound.dto.LedgerRequest request) {
        if (!"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只有管理员可以维护失物台账");
        }
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在"));
        item.setLedgerNo(trimToNull(request.ledgerNo()));
        item.setStoragePlace(trimToNull(request.storagePlace()));
        item.setOutboundNote(trimToNull(request.outboundNote()));
        item.setUpdatedAt(LocalDateTime.now());
        itemRepository.save(item);
        return ItemVO.from(item);
    }

    /**
     * 归还登记：管理员核验凭证后登记归还，写入归还时间、经办人与备注；
     * 未记录认领人时自动取该信息最近一次通过的认领申请人。
     */
    @Transactional
    public ItemVO registerReturn(LoginUser loginUser, Long id, com.dianchi.lostfound.dto.ReturnRequest request) {
        if (!"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只有管理员可以登记归还");
        }
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在"));
        if (Item.STATUS_REJECTED.equals(item.getStatus())) {
            throw new BusinessException("已下架的信息不能登记归还");
        }
        if (item.getClaimant() == null) {
            claimRepository.findByItemIdOrderByCreatedAtDesc(id).stream()
                    .filter(c -> "APPROVED".equals(c.getStatus()) && c.getApplicant() != null)
                    .findFirst()
                    .ifPresent(c -> item.setClaimant(c.getApplicant()));
        }
        LocalDateTime now = LocalDateTime.now();
        item.setStatus(Item.STATUS_RETURNED);
        item.setReturnAt(now);
        item.setReturnBy(loginUser.username());
        item.setReturnNote(trimToNull(request.note()));
        item.setUpdatedAt(now);
        itemRepository.save(item);
        if (item.getUser() != null) {
            notificationService.notify(item.getUser().getId(),
                    com.dianchi.lostfound.entity.Notification.TYPE_AUDIT,
                    "物品已登记归还",
                    "「" + item.getTitle() + "」已由管理员登记归还"
                            + (item.getClaimant() == null ? "" : "给 " + item.getClaimant().getNickname())
                            + "，归档为已物归原主。",
                    "/item/" + item.getId());
        }
        return ItemVO.from(item);
    }

    /** 管理后台删除违规信息，同时清理该信息下的全部留言 */    @Transactional
    public void adminDelete(LoginUser loginUser, Long id) {
        if (!"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只有管理员可以删除信息");
        }
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在"));
        messageRepository.deleteByItemId(id);
        claimRepository.deleteByItemId(id);
        favoriteRepository.deleteByItemId(id);
        reportRepository.deleteByItemId(id);
        itemRepository.delete(item);
    }

    @Transactional
    public ItemVO detail(Long id) {
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在或已删除"));
        // 待审核/已驳回的信息只有发布者本人或管理员可以查看详情
        if (!Item.STATUS_PUBLISHED.equals(item.getStatus()) && !Item.STATUS_RETURNED.equals(item.getStatus())) {
            LoginUser viewer = CurrentUser.getOrNull();
            boolean owner = viewer != null && item.getUser() != null && item.getUser().getId().equals(viewer.id());
            boolean admin = viewer != null && "ADMIN".equals(viewer.role());
            if (!owner && !admin) {
                throw new BusinessException(Item.STATUS_REJECTED.equals(item.getStatus())
                        ? "该信息已被管理员下架，暂不可查看"
                        : "该信息正在等待管理员审核，暂无查看权限");
            }
        }
        item.setViewCount(item.getViewCount() == null ? 1 : item.getViewCount() + 1);
        itemRepository.save(item);
        return ItemVO.from(item);
    }

    @Transactional
    public ItemVO create(LoginUser loginUser, ItemRequest request) {
        User user = userRepository.findById(loginUser.id()).orElseThrow(() -> new BusinessException("用户不存在"));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException("分类不存在"));
        String type = request.type().toUpperCase();
        if (!Item.TYPE_LOST.equals(type) && !Item.TYPE_FOUND.equals(type)) {
            throw new BusinessException("信息类型不合法");
        }
        Item item = new Item();
        item.setUser(user);
        item.setCategory(category);
        item.setType(type);
        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setLocation(request.location());
        item.setContact(request.contact());
        item.setImageUrl(request.imageUrl());
        item.setHappenTime(parseTime(request.happenTime()));
        item.setStatus(Item.STATUS_PENDING);
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());
        itemRepository.save(item);

        // 提醒全部管理员有新的待审核信息
        notificationService.notifyAdmins(
                com.dianchi.lostfound.entity.Notification.TYPE_AUDIT_TASK,
                "有新的待审核信息",
                (user.getNickname() == null ? user.getUsername() : user.getNickname())
                        + " 提交了「" + item.getTitle() + "」，请及时审核。",
                "/admin?tab=audit");
        return ItemVO.from(item);
    }

    @Transactional
    public ItemVO update(LoginUser loginUser, Long id, ItemRequest request) {
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在"));
        checkOwnerOrAdmin(loginUser, item);
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException("分类不存在"));
        item.setCategory(category);
        item.setType(request.type().toUpperCase());
        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setLocation(request.location());
        item.setContact(request.contact());
        // 图片：请求未携带该字段（null）时保留原图，只有显式传空串才表示删除图片，
        // 避免编辑信息时因漏传 imageUrl 把已有照片清空
        if (request.imageUrl() != null) {
            item.setImageUrl(request.imageUrl().isBlank() ? null : request.imageUrl().trim());
        }
        item.setHappenTime(parseTime(request.happenTime()));
        item.setUpdatedAt(LocalDateTime.now());
        // 管理员直接修改商品不改变审核状态（改完仍在原状态），发布者修改则重新进入待审核
        if (!"ADMIN".equals(loginUser.role())) {
            item.setStatus(Item.STATUS_PENDING);
            item.setAuditBy(null);
            item.setAuditAt(null);
            item.setRejectReason(null);
            // 发布者重新提交后提醒管理员审核，避免信息一直停在待审核
            notificationService.notifyAdmins(
                    com.dianchi.lostfound.entity.Notification.TYPE_AUDIT_TASK,
                    "有信息修改后重新提交",
                    (item.getUser().getNickname() == null ? item.getUser().getUsername() : item.getUser().getNickname())
                            + " 修改了「" + item.getTitle() + "」并重新提交，请审核。",
                    "/admin?tab=items");
        }
        itemRepository.save(item);
        return ItemVO.from(item);
    }

    @Transactional
    public void delete(LoginUser loginUser, Long id) {
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在"));
        checkOwnerOrAdmin(loginUser, item);
        itemRepository.delete(item);
    }

    /**
     * 状态流转：管理员审核 PENDING -> PUBLISHED / REJECTED；发布者认领完成 PUBLISHED -> RETURNED
     */
    @Transactional
    public ItemVO changeStatus(LoginUser loginUser, Long id, String status) {
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在"));
        String target = status == null ? "" : status.toUpperCase();
        boolean admin = "ADMIN".equals(loginUser.role());
        boolean owner = item.getUser().getId().equals(loginUser.id());

        switch (target) {
            case Item.STATUS_PUBLISHED, Item.STATUS_REJECTED -> {
                if (!admin) {
                    throw new BusinessException(403, "只有管理员可以审核信息");
                }
                if (!Item.STATUS_PENDING.equals(item.getStatus())) {
                    throw new BusinessException("只有待审核信息可以审核");
                }
            }
            case Item.STATUS_RETURNED -> {
                if (!owner && !admin) {
                    throw new BusinessException(403, "只有发布者可以标记为已归还");
                }
                if (!Item.STATUS_PUBLISHED.equals(item.getStatus())) {
                    throw new BusinessException("只有已发布的信息可以标记为已归还");
                }
            }
            default -> throw new BusinessException("不支持的状态流转");
        }
        item.setStatus(target);
        item.setUpdatedAt(LocalDateTime.now());
        itemRepository.save(item);
        return ItemVO.from(item);
    }

    public List<Item> topViewed() {
        return itemRepository.findTop5ByStatusOrderByViewCountDesc(Item.STATUS_PUBLISHED);
    }

    private void checkOwnerOrAdmin(LoginUser loginUser, Item item) {
        if (!item.getUser().getId().equals(loginUser.id()) && !"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只能操作自己发布的信息");
        }
    }

    private LocalDateTime parseTime(String time) {
        if (time == null || time.isBlank()) {
            return LocalDateTime.now();
        }
        String normalized = time.trim().replace("T", " ");
        if (normalized.length() == 16) {
            normalized = normalized + ":00";
        }
        return LocalDateTime.parse(normalized, FORMATTER);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
