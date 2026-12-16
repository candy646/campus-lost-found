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

    public ItemService(ItemRepository itemRepository, CategoryRepository categoryRepository, UserRepository userRepository) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<ItemVO> page(String type, Long categoryId, String status, String keyword, int page, int size) {
        // 首页/公开列表只展示管理员审核通过（PUBLISHED）的信息；
        // 其他状态（待审核 PENDING / 已驳回 REJECTED）仅管理员可查询
        String effectiveStatus = blankToNull(status);
        if (effectiveStatus == null || (!Item.STATUS_PUBLISHED.equalsIgnoreCase(effectiveStatus) && !CurrentUser.isAdminOrNull())) {
            effectiveStatus = Item.STATUS_PUBLISHED;
        }
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.DESC, "createdAt"));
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

    @Transactional
    public ItemVO detail(Long id) {
        Item item = itemRepository.findById(id).orElseThrow(() -> new BusinessException("信息不存在或已删除"));
        // 待审核/已驳回的信息只有发布者本人或管理员可以查看详情
        if (!Item.STATUS_PUBLISHED.equals(item.getStatus()) && !Item.STATUS_RETURNED.equals(item.getStatus())) {
            LoginUser viewer = CurrentUser.getOrNull();
            boolean owner = viewer != null && item.getUser() != null && item.getUser().getId().equals(viewer.id());
            boolean admin = viewer != null && "ADMIN".equals(viewer.role());
            if (!owner && !admin) {
                throw new BusinessException("该信息正在等待管理员审核，暂不可查看");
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
        item.setImageUrl(request.imageUrl());
        item.setHappenTime(parseTime(request.happenTime()));
        item.setUpdatedAt(LocalDateTime.now());
        item.setStatus(Item.STATUS_PENDING);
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
}
