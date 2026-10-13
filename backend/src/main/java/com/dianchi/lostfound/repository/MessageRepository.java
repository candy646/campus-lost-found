package com.dianchi.lostfound.repository;

import com.dianchi.lostfound.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByItemIdOrderByCreatedAtAsc(Long itemId);

    long countByItemId(Long itemId);
}
