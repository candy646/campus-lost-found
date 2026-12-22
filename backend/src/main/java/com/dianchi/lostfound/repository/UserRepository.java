package com.dianchi.lostfound.repository;

import com.dianchi.lostfound.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    /** 按角色查询，用于给全部管理员推送待审核提醒 */
    List<User> findByRole(String role);

    /** 管理后台用户列表：按用户名 / 昵称 / 手机号模糊检索 */
    @Query("""
            select u from User u
            where (:keyword is null
                   or u.username like concat('%', :keyword, '%')
                   or u.nickname like concat('%', :keyword, '%')
                   or u.phone like concat('%', :keyword, '%'))
            """)
    Page<User> search(@Param("keyword") String keyword, Pageable pageable);
}
