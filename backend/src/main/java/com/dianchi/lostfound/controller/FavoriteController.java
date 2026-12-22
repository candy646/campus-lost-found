package com.dianchi.lostfound.controller;

import com.dianchi.lostfound.common.ApiResponse;
import com.dianchi.lostfound.dto.FavoriteVO;
import com.dianchi.lostfound.security.CurrentUser;
import com.dianchi.lostfound.service.FavoriteService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    /** 收藏 / 取消收藏（切换） */
    @PostMapping("/items/{id}/favorite")
    public ApiResponse<Map<String, Object>> toggle(@PathVariable Long id) {
        return ApiResponse.ok(favoriteService.toggle(CurrentUser.get(), id));
    }

    /** 收藏状态与收藏数（未登录也能看数量） */
    @GetMapping("/items/{id}/favorite")
    public ApiResponse<Map<String, Object>> state(@PathVariable Long id) {
        return ApiResponse.ok(favoriteService.state(CurrentUser.getOrNull(), id));
    }

    /** 我的收藏 */
    @GetMapping("/favorites/mine")
    public ApiResponse<List<FavoriteVO>> mine() {
        return ApiResponse.ok(favoriteService.mine(CurrentUser.get()));
    }
}
