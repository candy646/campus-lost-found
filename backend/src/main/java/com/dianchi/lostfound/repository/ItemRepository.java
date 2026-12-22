package com.dianchi.lostfound.repository;

import com.dianchi.lostfound.entity.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    @Query("""
            select i from Item i
            where (:type is null or i.type = :type)
              and (:categoryId is null or i.category.id = :categoryId)
              and (:status is null or i.status = :status)
              and (:keyword is null
                   or i.title like concat('%', :keyword, '%')
                   or i.description like concat('%', :keyword, '%')
                   or i.location like concat('%', :keyword, '%'))
            """)
    Page<Item> search(@Param("type") String type,
                      @Param("categoryId") Long categoryId,
                      @Param("status") String status,
                      @Param("keyword") String keyword,
                      Pageable pageable);

    @Query("""
            select i from Item i
            where i.user.id = :userId
              and (:type is null or i.type = :type)
              and (:status is null or i.status = :status)
            order by i.createdAt desc
            """)
    Page<Item> searchMine(@Param("userId") Long userId,
                          @Param("type") String type,
                          @Param("status") String status,
                          Pageable pageable);

    long countByStatus(String status);

    long countByType(String type);

    long countByTypeAndStatus(String type, String status);

    @Query("select c.name, count(i) from Item i join i.category c group by c.name order by count(i) desc")
    List<Object[]> countGroupByCategory();

    List<Item> findByCreatedAtGreaterThanEqual(LocalDateTime start);

    List<Item> findTop5ByStatusOrderByViewCountDesc(String status);

    long countByUserId(Long userId);

    /** 下架超过指定时间的违规信息，供定时清理任务使用 */
    List<Item> findByStatusAndAuditAtBefore(String status, LocalDateTime time);
}
