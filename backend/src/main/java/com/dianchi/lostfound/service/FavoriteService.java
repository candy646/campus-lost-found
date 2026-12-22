package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.dto.FavoriteVO;
import com.dianchi.lostfound.entity.Favorite;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.FavoriteRepository;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 收藏：同学可收藏感兴趣的失物 / 招领信息，方便后续跟进核验进度 */
@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public FavoriteService(FavoriteRepository favoriteRepository, ItemRepository itemRepository,
                          UserRepository userRepository) {
        this.favoriteRepository = favoriteRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    /** 收藏 / 取消收藏（同一按钮切换），返回最新状态与收藏数 */
    @Transactional
    public Map<String, Object> toggle(LoginUser loginUser, Long itemId) {
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("信息不存在"));
        Map<String, Object> result = new LinkedHashMap<>();
        var existing = favoriteRepository.findByUserIdAndItemId(loginUser.id(), itemId);
        if (existing.isPresent()) {
            favoriteRepository.delete(existing.get());
            result.put("favorited", false);
        } else {
            User user = userRepository.findById(loginUser.id())
                    .orElseThrow(() -> new BusinessException("用户不存在"));
            Favorite favorite = new Favorite();
            favorite.setUser(user);
            favorite.setItem(item);
            favoriteRepository.save(favorite);
            result.put("favorited", true);
        }
        result.put("count", favoriteRepository.countByItemId(itemId));
        return result;
    }

    /** 当前用户是否已收藏某条信息 */
    @Transactional(readOnly = true)
    public Map<String, Object> state(LoginUser loginUser, Long itemId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("favorited", loginUser != null && favoriteRepository.existsByUserIdAndItemId(loginUser.id(), itemId));
        result.put("count", favoriteRepository.countByItemId(itemId));
        return result;
    }

    /** 我的收藏列表 */
    @Transactional(readOnly = true)
    public List<FavoriteVO> mine(LoginUser loginUser) {
        return favoriteRepository.findByUserIdOrderByCreatedAtDesc(loginUser.id()).stream()
                .filter(f -> f.getItem() != null)
                .map(f -> new FavoriteVO(
                        f.getId(),
                        f.getItem().getId(),
                        f.getItem().getTitle(),
                        f.getItem().getImageUrl(),
                        f.getItem().getType(),
                        f.getItem().getStatus(),
                        f.getItem().getLocation(),
                        f.getCreatedAt()))
                .toList();
    }
}
