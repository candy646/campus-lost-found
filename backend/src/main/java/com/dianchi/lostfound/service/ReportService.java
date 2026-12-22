package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.ReportVO;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.entity.Report;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.ReportRepository;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 违规举报：任何登录同学都能举报虚假 / 过期 / 广告信息，
 * 管理员处理后（下架或忽略）会通知举报人，形成“同学监督 + 管理员处置”的闭环。
 */
@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final ItemService itemService;
    private final NotificationService notificationService;

    public ReportService(ReportRepository reportRepository, ItemRepository itemRepository,
                         UserRepository userRepository, ItemService itemService,
                         NotificationService notificationService) {
        this.reportRepository = reportRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.itemService = itemService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ReportVO create(LoginUser loginUser, Long itemId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("请填写举报原因");
        }
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("信息不存在"));
        if (item.getUser() != null && item.getUser().getId().equals(loginUser.id())) {
            throw new BusinessException("不能举报自己发布的信息");
        }
        if (Report.STATUS_HANDLED.equals(item.getStatus())) {
            throw new BusinessException("该信息已处理");
        }
        User reporter = userRepository.findById(loginUser.id())
                .orElseThrow(() -> new BusinessException("用户不存在"));
        Report report = new Report();
        report.setItem(item);
        report.setReporter(reporter);
        report.setReason(reason.trim());
        report.setStatus(Report.STATUS_PENDING);
        reportRepository.save(report);

        notificationService.notifyAdmins(
                com.dianchi.lostfound.entity.Notification.TYPE_AUDIT_TASK,
                "收到新的举报",
                reporter.getNickname() + " 举报「" + item.getTitle() + "」："
                        + (report.getReason().length() > 40 ? report.getReason().substring(0, 40) + "…" : report.getReason()),
                "/admin?tab=reports");
        return toVO(report);
    }

    @Transactional(readOnly = true)
    public PageResult<ReportVO> page(String status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), 50));
        Page<Report> result = (status == null || status.isBlank())
                ? reportRepository.findAllByOrderByCreatedAtDesc(pageable)
                : reportRepository.findByStatusOrderByCreatedAtAsc(status.toUpperCase(), pageable);
        return new PageResult<>(result.getContent().stream().map(this::toVO).toList(),
                result.getTotalElements(), Math.max(page, 1), Math.max(size, 1));
    }

    @Transactional(readOnly = true)
    public long countPending() {
        return reportRepository.countByStatus(Report.STATUS_PENDING);
    }

    /**
     * 处理举报：OFFLINE 下架该信息（同时把举报标记为已处理），IGNORE 忽略举报。
     * 两种结果都会通知举报人。
     */
    @Transactional
    public ReportVO handle(LoginUser loginUser, Long reportId, String action, String note) {
        if (!"ADMIN".equals(loginUser.role())) {
            throw new BusinessException(403, "只有管理员可以处理举报");
        }
        Report report = reportRepository.findById(reportId).orElseThrow(() -> new BusinessException("举报记录不存在"));
        if (!Report.STATUS_PENDING.equals(report.getStatus())) {
            throw new BusinessException("该举报已处理");
        }
        String target = action == null ? "" : action.toUpperCase();
        String detail = note == null || note.isBlank() ? null : note.trim();
        if ("OFFLINE".equals(target)) {
            String reason = detail == null ? "内容被同学举报，管理员核实后下架" : detail;
            itemService.adminAudit(loginUser, report.getItem().getId(), Item.STATUS_REJECTED, reason);
            report.setStatus(Report.STATUS_HANDLED);
            report.setHandleNote(reason);
        } else if ("IGNORE".equals(target)) {
            report.setStatus(Report.STATUS_IGNORED);
            report.setHandleNote(detail == null ? "经核实信息正常，举报不成立" : detail);
        } else {
            throw new BusinessException("处理方式只能是 OFFLINE 或 IGNORE");
        }
        report.setHandledBy(loginUser.username());
        report.setHandledAt(LocalDateTime.now());
        reportRepository.save(report);

        notificationService.notify(
                report.getReporter() == null ? null : report.getReporter().getId(),
                com.dianchi.lostfound.entity.Notification.TYPE_AUDIT,
                Report.STATUS_HANDLED.equals(report.getStatus()) ? "举报已被处理" : "举报核查结果",
                "你举报的「" + report.getItem().getTitle() + "」"
                        + (Report.STATUS_HANDLED.equals(report.getStatus())
                           ? "已核实违规并下架，感谢你的监督。"
                           : "经核实暂无违规，已保留该信息。") + "处理说明：" + report.getHandleNote(),
                "/item/" + report.getItem().getId());
        return toVO(report);
    }

    private ReportVO toVO(Report r) {
        Item item = r.getItem();
        return new ReportVO(
                r.getId(),
                item == null ? null : item.getId(),
                item == null ? null : item.getTitle(),
                item == null ? null : item.getImageUrl(),
                item == null ? null : item.getStatus(),
                item == null || item.getUser() == null ? null : item.getUser().getNickname(),
                r.getReporter() == null ? null : r.getReporter().getId(),
                r.getReporter() == null ? null : r.getReporter().getNickname(),
                r.getReason(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getHandledBy(),
                r.getHandledAt(),
                r.getHandleNote());
    }
}
