package com.dianchi.lostfound.controller;

import com.dianchi.lostfound.common.ApiResponse;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.ReportVO;
import com.dianchi.lostfound.security.CurrentUser;
import com.dianchi.lostfound.service.ReportService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** 举报某条信息 */
    @PostMapping("/items/{id}/reports")
    public ApiResponse<ReportVO> create(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(reportService.create(CurrentUser.get(), id, body.get("reason")));
    }

    /** 后台举报列表（可按状态筛选，默认全部） */
    @GetMapping("/admin/reports")
    public ApiResponse<PageResult<ReportVO>> page(@RequestParam(required = false) String status,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        if (!CurrentUser.isAdmin()) { throw new com.dianchi.lostfound.common.BusinessException(403, "只有管理员可以处理举报"); }
        return ApiResponse.ok(reportService.page(status, page, size));
    }

    /** 待处理举报数量（后台角标） */
    @GetMapping("/admin/reports/pending-count")
    public ApiResponse<Map<String, Long>> pendingCount() {
        if (!CurrentUser.isAdmin()) { throw new com.dianchi.lostfound.common.BusinessException(403, "只有管理员可以处理举报"); }
        return ApiResponse.ok(Map.of("count", reportService.countPending()));
    }

    /** 处理举报：OFFLINE 下架信息 / IGNORE 忽略 */
    @PatchMapping("/admin/reports/{id}")
    public ApiResponse<ReportVO> handle(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(reportService.handle(CurrentUser.get(), id, body.get("action"), body.get("note")));
    }
}

