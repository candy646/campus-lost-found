package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.dto.ClaimRequest;
import com.dianchi.lostfound.dto.ClaimVO;
import com.dianchi.lostfound.entity.Claim;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.ClaimRepository;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * 认领申请与凭证核验：把“捡到 → 审核 → 认领 → 归还”串成完整闭环。
 * 认领通过后写入 item.claimant，状态置为 RETURNED，并通知申请人与其他落选者。
 */
@Service
public class ClaimService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ClaimRepository claimRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ClaimService(ClaimRepository claimRepository, ItemRepository itemRepository,
                        UserRepository userRepository, NotificationService notificationService) {
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    /** 提交认领申请：只能认领已发布的信息，不能认领自己发布的信息，同一信息不能重复提交待审核申请 */
    @Transactional
    public ClaimVO apply(LoginUser loginUser, Long itemId, ClaimRequest request) {
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("信息不存在"));
        if (!Item.STATUS_PUBLISHED.equals(item.getStatus())) {
            throw new BusinessException("该信息当前不接受认领申请");
        }
        if ("ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "管理员账号不参与认领，请由失主本人提交申请");
        }
        if (item.getUser() != null && item.getUser().getId().equals(loginUser.id())) {
            throw new BusinessException("不能认领自己发布的信息");
        }
        if (claimRepository.existsByItemIdAndApplicantIdAndStatus(itemId, loginUser.id(), Claim.STATUS_PENDING)) {
            throw new BusinessException("你已提交过认领申请，请等待核验结果");
        }
        User applicant = userRepository.findById(loginUser.id())
                .orElseThrow(() -> new BusinessException("用户不存在"));

        Claim claim = new Claim();
        claim.setItem(item);
        claim.setApplicant(applicant);
        claim.setFeatures(request.features().trim());
        claim.setLostPlace(blankToNull(request.lostPlace()));
        claim.setLostTime(parseTime(request.lostTime()));
        claim.setContact(blankToNull(request.contact()));
        claim.setEvidenceUrl(blankToNull(request.evidenceUrl()));
        claim.setStatus(Claim.STATUS_PENDING);
        claim.setCreatedAt(LocalDateTime.now());
        claimRepository.save(claim);

        notificationService.notify(
                item.getUser() == null ? null : item.getUser().getId(),
                com.dianchi.lostfound.entity.Notification.TYPE_CLAIM,
                "收到新的认领申请",
                applicant.getNickname() + " 申请认领「" + item.getTitle() + "」，请核对物品特征后处理。",
                "/item/" + item.getId());
        return ClaimVO.from(claim);
    }

    /** 某条信息下的全部认领申请：仅发布者本人或管理员可看 */
    @Transactional(readOnly = true)
    public List<ClaimVO> listByItem(LoginUser loginUser, Long itemId) {
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("信息不存在"));
        boolean admin = "ADMIN".equals(loginUser.role());
        boolean owner = item.getUser() != null && item.getUser().getId().equals(loginUser.id());
        if (!admin && !owner) {
            throw new BusinessException(403, "只有发布者或管理员可以查看认领申请");
        }
        return claimRepository.findByItemIdOrderByCreatedAtDesc(itemId).stream().map(ClaimVO::from).toList();
    }

    /** 我提交的认领申请 */
    @Transactional(readOnly = true)
    public List<ClaimVO> mine(LoginUser loginUser) {
        return claimRepository.findByApplicantIdOrderByCreatedAtDesc(loginUser.id())
                .stream().map(ClaimVO::from).toList();
    }

    /** 管理后台认领核验列表：status 为空查全部，默认待核验 */
    @Transactional(readOnly = true)
    public com.dianchi.lostfound.common.PageResult<ClaimVO> pageAdmin(String status, int page, int size) {
        var pageable = org.springframework.data.domain.PageRequest.of(Math.max(page, 1) - 1, Math.max(size, 1));
        String target = (status == null || status.isBlank()) ? null : status.toUpperCase();
        var result = target == null
                ? claimRepository.findAllByOrderByCreatedAtDesc(pageable)
                : claimRepository.findByStatusOrderByCreatedAtDesc(target, pageable);
        List<ClaimVO> list = result.getContent().stream().map(ClaimVO::from).toList();
        return new com.dianchi.lostfound.common.PageResult<>(list, result.getTotalElements(),
                Math.max(page, 1), Math.max(size, 1));
    }

    /**
     * 核验认领申请：通过则信息置为已归还并记录认领人，其余待审申请自动关闭并通知；
     * 驳回需填写理由，通知申请人。
     */
    @Transactional
    public ClaimVO review(LoginUser loginUser, Long claimId, String status, String reason) {
        Claim claim = claimRepository.findById(claimId).orElseThrow(() -> new BusinessException("认领申请不存在"));
        Item item = claim.getItem();
        boolean admin = "ADMIN".equals(loginUser.role());
        boolean owner = item != null && item.getUser() != null && item.getUser().getId().equals(loginUser.id());
        if (!admin && !owner) {
            throw new BusinessException(403, "只有发布者或管理员可以核验认领申请");
        }
        if (!Claim.STATUS_PENDING.equals(claim.getStatus())) {
            throw new BusinessException("该认领申请已处理");
        }
        String target = status == null ? "" : status.toUpperCase();
        if (!Claim.STATUS_APPROVED.equals(target) && !Claim.STATUS_REJECTED.equals(target)) {
            throw new BusinessException("核验结果只能是 APPROVED 或 REJECTED");
        }

        claim.setStatus(target);
        claim.setHandledBy(loginUser.username());
        claim.setHandledAt(LocalDateTime.now());
        claim.setRejectReason(Claim.STATUS_REJECTED.equals(target)
                ? (reason == null || reason.isBlank() ? "物品特征描述与实物不符" : reason.trim())
                : null);
        claimRepository.save(claim);

        if (Claim.STATUS_APPROVED.equals(target)) {
            if (!Item.STATUS_PUBLISHED.equals(item.getStatus())) {
                throw new BusinessException("只有已发布的信息可以完成归还");
            }
            item.setStatus(Item.STATUS_RETURNED);
            item.setClaimant(claim.getApplicant());
            item.setUpdatedAt(LocalDateTime.now());
            itemRepository.save(item);

            notificationService.notify(
                    claim.getApplicant() == null ? null : claim.getApplicant().getId(),
                    com.dianchi.lostfound.entity.Notification.TYPE_CLAIM,
                    "认领申请已通过",
                    "「" + item.getTitle() + "」的认领申请已通过核验，请尽快联系对方取回物品。",
                    "/item/" + item.getId());

            // 同一信息的其他待审核申请自动关闭，避免多人同时来认领同一件物品
            for (Claim other : claimRepository.findByItemIdOrderByCreatedAtDesc(item.getId())) {
                if (other.getId().equals(claim.getId()) || !Claim.STATUS_PENDING.equals(other.getStatus())) {
                    continue;
                }
                other.setStatus(Claim.STATUS_REJECTED);
                other.setHandledBy(loginUser.username());
                other.setHandledAt(LocalDateTime.now());
                other.setRejectReason("该物品已由其他申请人认领并归还");
                claimRepository.save(other);
                notificationService.notify(
                        other.getApplicant() == null ? null : other.getApplicant().getId(),
                        com.dianchi.lostfound.entity.Notification.TYPE_CLAIM,
                        "认领申请未通过",
                        "「" + item.getTitle() + "」已由其他同学认领归还，本次申请自动关闭。",
                        "/item/" + item.getId());
            }
        } else {
            notificationService.notify(
                    claim.getApplicant() == null ? null : claim.getApplicant().getId(),
                    com.dianchi.lostfound.entity.Notification.TYPE_CLAIM,
                    "认领申请未通过",
                    "「" + (item == null ? "" : item.getTitle()) + "」的认领申请被驳回，理由：" + claim.getRejectReason(),
                    item == null ? null : "/item/" + item.getId());
        }
        return ClaimVO.from(claim);
    }

    /** 申请人撤回自己待审核的认领申请（提交错物品、信息有误时可自行撤销） */
    @Transactional
    public ClaimVO cancel(LoginUser loginUser, Long claimId) {
        Claim claim = claimRepository.findById(claimId).orElseThrow(() -> new BusinessException("认领申请不存在"));
        if (claim.getApplicant() == null || !claim.getApplicant().getId().equals(loginUser.id())) {
            throw new BusinessException(403, "只能撤回自己提交的认领申请");
        }
        if (!Claim.STATUS_PENDING.equals(claim.getStatus())) {
            throw new BusinessException("该申请已处理，无法撤回");
        }
        claim.setStatus(Claim.STATUS_CANCELED);
        claim.setHandledAt(LocalDateTime.now());
        claim.setRejectReason("申请人自行撤回");
        claimRepository.save(claim);

        // 告知发布者该申请已撤回，减少无效等待
        Item item = claim.getItem();
        notificationService.notify(
                item == null || item.getUser() == null ? null : item.getUser().getId(),
                com.dianchi.lostfound.entity.Notification.TYPE_CLAIM,
                "认领申请已撤回",
                "「" + (item == null ? "" : item.getTitle()) + "」的一条认领申请已被申请人撤回。",
                item == null ? null : "/item/" + item.getId());
        return ClaimVO.from(claim);
    }

    /** 我当前对某条信息的认领状态（用于详情页按钮状态） */    @Transactional(readOnly = true)
    public Optional<ClaimVO> myClaimOfItem(LoginUser loginUser, Long itemId) {
        return claimRepository.findByItemIdOrderByCreatedAtDesc(itemId).stream()
                .filter(c -> c.getApplicant() != null && c.getApplicant().getId().equals(loginUser.id()))
                .findFirst()
                .map(ClaimVO::from);
    }

    @Transactional(readOnly = true)
    public long countPending() {
        return claimRepository.countByStatus(Claim.STATUS_PENDING);
    }

    private LocalDateTime parseTime(String time) {
        if (time == null || time.isBlank()) {
            return null;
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
