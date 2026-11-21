package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.dto.MessageRequest;
import com.dianchi.lostfound.dto.MessageVO;
import com.dianchi.lostfound.entity.Item;
import com.dianchi.lostfound.entity.Message;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.ItemRepository;
import com.dianchi.lostfound.repository.MessageRepository;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public MessageService(MessageRepository messageRepository, ItemRepository itemRepository, UserRepository userRepository) {
        this.messageRepository = messageRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<MessageVO> listByItem(Long itemId) {
        return messageRepository.findByItemIdOrderByCreatedAtAsc(itemId).stream()
                .map(MessageVO::from)
                .toList();
    }

    @Transactional
    public MessageVO add(LoginUser loginUser, Long itemId, MessageRequest request) {
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("信息不存在"));
        User user = userRepository.findById(loginUser.id()).orElseThrow(() -> new BusinessException("用户不存在"));
        Message message = new Message();
        message.setItem(item);
        message.setFromUser(user);
        message.setContent(request.content());
        message.setCreatedAt(LocalDateTime.now());
        messageRepository.save(message);
        return MessageVO.from(message);
    }
}
