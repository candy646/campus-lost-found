package com.dianchi.lostfound.controller;

import com.dianchi.lostfound.common.ApiResponse;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.AdminStatsVO;
import com.dianchi.lostfound.dto.AuditRequest;
import com.dianchi.lostfound.dto.ClaimVO;
import com.dianchi.lostfound.dto.EnabledRequest;
import com.dianchi.lostfound.dto.ItemVO;
import com.dianchi.lostfound.dto.LedgerRequest;
import com.dianchi.lostfound.dto.MessageAdminVO;
import com.dianchi.lostfound.dto.ReturnRequest;
import com.dianchi.lostfound.dto.UserAdminVO;
import com.dianchi.lostfound.security.CurrentUser;
import com.dianchi.lostfound.service.AdminUserService;
import com.dianchi.lostfound.service.ClaimService;
import com.dianchi.lostfound.service.CleanupService;
import com.dianchi.lostfound.service.ItemService;
import com.dianchi.lostfound.service.MessageService;
import com.dianchi.lostfound.service.StatsService;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端接口，统一由 SecurityConfig 的 /api/admin/** hasRole(ADMIN) 兜底。
 * 覆盖信息审核与全量管理、留言审核、用户管理三类功能。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final MessageService messageService;
    private final ItemService itemService;
    private final AdminUserService adminUserService;
    private final CleanupService cleanupService;
    private final StatsService statsService;
    private final ClaimService claimService;

    public AdminController(MessageService messageService, ItemService itemService,
                           AdminUserService adminUserService, CleanupService cleanupService,
                           StatsService statsService, ClaimService claimService) {
        this.messageService = messageService;
        this.itemService = itemService;
        this.adminUserService = adminUserService;
        this.cleanupService = cleanupService;
        this.statsService = statsService;
        this.claimService = claimService;
    }

    /* ==================== 信息管理 ==================== */

    /** 手动清理已过保留期（7 天）的下架信息，返回清理条数 */
    @PostMapping("/items/cleanup")
    public ApiResponse<Integer> cleanExpired() {
        return ApiResponse.ok(cleanupService.purgeExpired());
    }

    /** 全部信息：不传 status 查全部，可按 PENDING / PUBLISHED / REJECTED / RETURNED 与关键字筛选 */
    @GetMapping("/items")
    public ApiResponse<PageResult<ItemVO>> items(@RequestParam(required = false) String status,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(itemService.pageAll(status, keyword, page, size));
    }

    /** 审核 / 下架：PUBLISHED 通过，REJECTED 驳回或下架，reason 记录驳回理由 */
    @PatchMapping("/items/{id}/status")
    public ApiResponse<ItemVO> auditItem(@PathVariable Long id, @RequestBody AuditRequest request) {
        return ApiResponse.ok(itemService.adminAudit(CurrentUser.get(), id, request.status(), request.reason()));
    }

    /** 删除违规信息，连带删除该信息下的留言 */
    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> deleteItem(@PathVariable Long id) {
        itemService.adminDelete(CurrentUser.get(), id);
        return ApiResponse.ok(null);
    }

    /** 失物台账登记：入库编号、存放位置、出库去向 */
    @PatchMapping("/items/{id}/ledger")
    public ApiResponse<ItemVO> ledger(@PathVariable Long id, @RequestBody LedgerRequest request) {
        return ApiResponse.ok(itemService.updateLedger(CurrentUser.get(), id, request));
    }

    /** 归还登记：核验凭证后登记归还，记录归还时间、经办人与备注 */
    @PatchMapping("/items/{id}/return")
    public ApiResponse<ItemVO> registerReturn(@PathVariable Long id, @RequestBody ReturnRequest request) {
        return ApiResponse.ok(itemService.registerReturn(CurrentUser.get(), id, request));
    }

    /** 管理后台基础数据统计：认领成功率、处理时效、高发地点与时段 */
    @GetMapping("/stats/extra")
    public ApiResponse<AdminStatsVO> statsExtra() {
        return ApiResponse.ok(statsService.adminExtra());
    }

    /** 认领核验列表：status 为空查全部 */
    @GetMapping("/claims")
    public ApiResponse<PageResult<ClaimVO>> claims(@RequestParam(required = false) String status,
                                                   @RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(claimService.pageAdmin(status, page, size));
    }

    /* ==================== 留言审核 ==================== */

    /** 留言管理：status 为空查全部，可按留言内容 / 所属信息标题关键字检索 */
    @GetMapping("/messages")
    public ApiResponse<PageResult<MessageAdminVO>> messages(@RequestParam(required = false) String status,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(defaultValue = "1") int page,
                                                            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(messageService.pageAdmin(status, keyword, page, size));
    }

    /** 管理员删除违规留言，并通知留言人 */
    @DeleteMapping("/messages/{id}")
    public ApiResponse<Void> deleteMessage(@PathVariable Long id) {
        messageService.adminDelete(CurrentUser.get(), id);
        return ApiResponse.ok(null);
    }

    /** 留言审核：PUBLISHED 通过 / REJECTED 驳回，reason 记录驳回理由 */
    @PatchMapping("/messages/{id}/status")
    public ApiResponse<MessageAdminVO> review(@PathVariable Long id, @RequestBody AuditRequest request) {
        return ApiResponse.ok(messageService.review(CurrentUser.get(), id, request.status(), request.reason()));
    }

    /* ==================== 用户管理 ==================== */

    @GetMapping("/users")
    public ApiResponse<PageResult<UserAdminVO>> users(@RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(adminUserService.page(keyword, page, size));
    }

    /** 禁用 / 解禁账号：enabled=true 解禁，false 禁用 */
    @PatchMapping("/users/{id}/enabled")
    public ApiResponse<UserAdminVO> setEnabled(@PathVariable Long id, @RequestBody EnabledRequest request) {
        return ApiResponse.ok(adminUserService.setEnabled(CurrentUser.get(), id, request.enabled()));
    }

    /** 重置密码为 123456 */
    @PatchMapping("/users/{id}/password")
    public ApiResponse<String> resetPassword(@PathVariable Long id) {
        return ApiResponse.ok(adminUserService.resetPassword(CurrentUser.get(), id));
    }
}
