package com.dianchi.lostfound.controller;

import com.dianchi.lostfound.common.ApiResponse;
import com.dianchi.lostfound.dto.AuditRequest;
import com.dianchi.lostfound.dto.ClaimRequest;
import com.dianchi.lostfound.dto.ClaimVO;
import com.dianchi.lostfound.security.CurrentUser;
import com.dianchi.lostfound.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    /** 对某条信息提交认领申请 */
    @PostMapping("/items/{id}/claims")
    public ApiResponse<ClaimVO> apply(@PathVariable Long id, @Valid @RequestBody ClaimRequest request) {
        return ApiResponse.ok(claimService.apply(CurrentUser.get(), id, request));
    }

    /** 某条信息下的认领申请列表（发布者 / 管理员） */
    @GetMapping("/items/{id}/claims")
    public ApiResponse<List<ClaimVO>> listByItem(@PathVariable Long id) {
        return ApiResponse.ok(claimService.listByItem(CurrentUser.get(), id));
    }

    /** 我提交的认领申请 */
    @GetMapping("/claims/mine")
    public ApiResponse<List<ClaimVO>> mine() {
        return ApiResponse.ok(claimService.mine(CurrentUser.get()));
    }

    /** 我对某条信息的认领状态，未提交返回 null */
    @GetMapping("/items/{id}/claims/mine")
    public ApiResponse<ClaimVO> myClaim(@PathVariable Long id) {
        return ApiResponse.ok(claimService.myClaimOfItem(CurrentUser.get(), id).orElse(null));
    }

    /** 核验认领申请：APPROVED 通过 / REJECTED 驳回（附理由） */
    @PatchMapping("/claims/{id}/review")
    public ApiResponse<ClaimVO> review(@PathVariable Long id, @RequestBody AuditRequest request) {
        return ApiResponse.ok(claimService.review(CurrentUser.get(), id, request.status(), request.reason()));
    }

    /** 申请人撤回自己待审核的认领申请 */
    @PatchMapping("/claims/{id}/cancel")
    public ApiResponse<ClaimVO> cancel(@PathVariable Long id) {
        return ApiResponse.ok(claimService.cancel(CurrentUser.get(), id));
    }

    /** 待处理认领数量（详情页 / 后台角标） */
    @GetMapping("/claims/pending-count")
    public ApiResponse<Map<String, Long>> pendingCount() {
        return ApiResponse.ok(Map.of("count", claimService.countPending()));
    }
}
