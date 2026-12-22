package com.dianchi.lostfound.repository;

import com.dianchi.lostfound.entity.Claim;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    /** 管理后台认领核验列表：status 为空查全部 */
    Page<Claim> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    Page<Claim> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Claim> findByItemIdOrderByCreatedAtDesc(Long itemId);

    List<Claim> findByApplicantIdOrderByCreatedAtDesc(Long applicantId);

    boolean existsByItemIdAndApplicantIdAndStatus(Long itemId, Long applicantId, String status);

    long countByStatus(String status);

    void deleteByItemId(Long itemId);

    long countByApplicantId(Long applicantId);
}
