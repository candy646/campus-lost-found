package com.dianchi.lostfound.repository;

import com.dianchi.lostfound.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    /** 管理后台留言管理：按审核状态 + 关键字（留言内容 / 所属信息标题）检索 */
    @Query("""
            select m from Message m
            where (:status is null or m.status = :status)
              and (:keyword is null
                   or m.content like concat('%', :keyword, '%')
                   or m.item.title like concat('%', :keyword, '%'))
            order by m.createdAt desc
            """)
    Page<Message> searchAdmin(@Param("status") String status,
                              @Param("keyword") String keyword,
                              Pageable pageable);

    List<Message> findByItemIdOrderByCreatedAtAsc(Long itemId);

    List<Message> findByItemIdAndStatusOrderByCreatedAtAsc(Long itemId, String status);

    List<Message> findByItemIdAndFromUserIdOrderByCreatedAtAsc(Long itemId, Long userId);

    Page<Message> findByStatusOrderByCreatedAtAsc(String status, Pageable pageable);

    long countByStatus(String status);

    long countByItemId(Long itemId);

    /** 删除信息时一并清除其下留言 */
    void deleteByItemId(Long itemId);
}
