package com.example.aistudyassistant.modules.message.service;

import com.example.aistudyassistant.common.PageResult;
import com.example.aistudyassistant.modules.message.dto.MessageVO;
import com.example.aistudyassistant.modules.message.dto.UnreadCountVO;

import java.util.List;

public interface MessageService {
    void send(Long userId, String type, String title, String content, Long relatedId, String relatedType);

    void sendToUsers(List<Long> userIds, String type, String title, String content);

    void sendToRole(String roleCode, String type, String title, String content);

    void sendBroadcast(String type, String title, String content);

    PageResult<MessageVO> list(Long userId, String type, int page, int size);

    void markRead(Long userId, Long id);

    void markAllRead(Long userId);

    void delete(Long userId, Long id);

    UnreadCountVO getUnreadCount(Long userId);
}
