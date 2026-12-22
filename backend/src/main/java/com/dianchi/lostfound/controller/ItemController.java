package com.dianchi.lostfound.controller;

import com.dianchi.lostfound.common.ApiResponse;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.ItemRequest;
import com.dianchi.lostfound.dto.ItemVO;
import com.dianchi.lostfound.dto.MessageRequest;
import com.dianchi.lostfound.dto.MessageVO;
import com.dianchi.lostfound.dto.StatusRequest;
import com.dianchi.lostfound.security.CurrentUser;
import com.dianchi.lostfound.service.ItemService;
import com.dianchi.lostfound.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;
    private final MessageService messageService;

    public ItemController(ItemService itemService, MessageService messageService) {
        this.itemService = itemService;
        this.messageService = messageService;
    }

    @GetMapping
    public ApiResponse<PageResult<ItemVO>> page(@RequestParam(required = false) String type,
                                                @RequestParam(required = false) Long categoryId,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String sort,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "8") int size) {
        return ApiResponse.ok(itemService.page(type, categoryId, status, keyword, sort, page, size));
    }

    @GetMapping("/mine")
    public ApiResponse<PageResult<ItemVO>> mine(@RequestParam(required = false) String type,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "8") int size) {
        return ApiResponse.ok(itemService.pageMine(CurrentUser.get(), type, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<ItemVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(itemService.detail(id));
    }

    @PostMapping
    public ApiResponse<ItemVO> create(@Valid @RequestBody ItemRequest request) {
        return ApiResponse.ok(itemService.create(CurrentUser.get(), request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ItemVO> update(@PathVariable Long id, @Valid @RequestBody ItemRequest request) {
        return ApiResponse.ok(itemService.update(CurrentUser.get(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        itemService.delete(CurrentUser.get(), id);
        return ApiResponse.ok();
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<ItemVO> changeStatus(@PathVariable Long id, @RequestBody StatusRequest request) {
        return ApiResponse.ok(itemService.changeStatus(CurrentUser.get(), id, request.status()));
    }

    @GetMapping("/{id}/messages")
    public ApiResponse<List<MessageVO>> messages(@PathVariable Long id) {
        // 公开接口：未登录只看到已审核通过的留言，登录用户额外看到自己待审核的留言
        return ApiResponse.ok(messageService.listByItem(id, CurrentUser.getOrNull()));
    }

    @PostMapping("/{id}/messages")
    public ApiResponse<MessageVO> addMessage(@PathVariable Long id, @Valid @RequestBody MessageRequest request) {
        return ApiResponse.ok(messageService.add(CurrentUser.get(), id, request));
    }

    @DeleteMapping("/{id}/messages/{messageId}")
    public ApiResponse<Void> deleteMessage(@PathVariable Long id, @PathVariable Long messageId) {
        messageService.delete(CurrentUser.get(), id, messageId);
        return ApiResponse.ok();
    }
}
