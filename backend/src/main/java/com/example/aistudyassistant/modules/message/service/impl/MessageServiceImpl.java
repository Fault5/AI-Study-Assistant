package com.example.aistudyassistant.modules.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.common.PageResult;
import com.example.aistudyassistant.modules.message.dto.MessageVO;
import com.example.aistudyassistant.modules.message.dto.UnreadCountVO;
import com.example.aistudyassistant.modules.message.entity.Message;
import com.example.aistudyassistant.modules.message.mapper.MessageMapper;
import com.example.aistudyassistant.modules.message.service.MessageService;
import com.example.aistudyassistant.modules.user.mapper.UserQueryMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MessageServiceImpl implements MessageService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MessageMapper messageMapper;
    private final UserQueryMapper userQueryMapper;

    public MessageServiceImpl(MessageMapper messageMapper, UserQueryMapper userQueryMapper) {
        this.messageMapper = messageMapper;
        this.userQueryMapper = userQueryMapper;
    }

    @Override
    public void send(Long userId, String type, String title, String content, Long relatedId, String relatedType) {
        Message message = new Message();
        message.setUserId(userId);
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setRelatedId(relatedId);
        message.setRelatedType(relatedType);
        message.setIsRead(0);
        messageMapper.insert(message);
    }

    @Override
    public void sendToUsers(List<Long> userIds, String type, String title, String content) {
        for (Long userId : userIds) {
            send(userId, type, title, content, null, null);
        }
    }

    @Override
    public void sendToRole(String roleCode, String type, String title, String content) {
        List<Long> userIds = userQueryMapper.selectUserIdsByRoleCode(roleCode);
        for (Long userId : userIds) {
            send(userId, type, title, content, null, null);
        }
    }

    @Override
    public void sendBroadcast(String type, String title, String content) {
        List<Long> allUserIds = userQueryMapper.selectAllUserIds();
        for (Long userId : allUserIds) {
            send(userId, type, title, content, null, null);
        }
    }

    @Override
    public PageResult<MessageVO> list(Long userId, String type, int page, int size) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(StringUtils.hasText(type), Message::getType, type)
                .orderByDesc(Message::getCreateTime);

        Page<Message> pageResult = messageMapper.selectPage(new Page<>(page, size), wrapper);

        return PageResult.of(pageResult.getTotal(), size, page,
                pageResult.getRecords().stream().map(this::toVO).toList());
    }

    @Override
    public void markRead(Long userId, Long id) {
        Message message = getOwnedMessage(userId, id);
        message.setIsRead(1);
        message.setReadAt(LocalDateTime.now());
        messageMapper.updateById(message);
    }

    @Override
    public void markAllRead(Long userId) {
        LambdaUpdateWrapper<Message> updateWrapper = new LambdaUpdateWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, 0)
                .set(Message::getIsRead, 1)
                .set(Message::getReadAt, LocalDateTime.now());
        messageMapper.update(null, updateWrapper);
    }

    @Override
    public void delete(Long userId, Long id) {
        Message message = getOwnedMessage(userId, id);
        messageMapper.deleteById(message.getId());
    }

    @Override
    public UnreadCountVO getUnreadCount(Long userId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, 0);

        Map<String, Long> countMap = new HashMap<>();
        countMap.put("total", messageMapper.selectCount(wrapper));

        for (String type : new String[]{"REMIND", "ACHIEVEMENT", "SYSTEM", "REVIEW"}) {
            countMap.put(type.toLowerCase(), messageMapper.selectCount(
                    new LambdaQueryWrapper<Message>()
                            .eq(Message::getUserId, userId)
                            .eq(Message::getIsRead, 0)
                            .eq(Message::getType, type)));
        }

        UnreadCountVO vo = new UnreadCountVO();
        vo.setTotal(countMap.get("total"));
        vo.setRemind(countMap.get("remind"));
        vo.setAchievement(countMap.get("achievement"));
        vo.setSystem(countMap.get("system"));
        vo.setReview(countMap.get("review"));
        return vo;
    }

    private Message getOwnedMessage(Long userId, Long id) {
        Message message = messageMapper.selectById(id);
        if (message == null) {
            throw new BusinessException(404, "消息不存在");
        }
        if (!userId.equals(message.getUserId())) {
            throw new BusinessException(403, "无权访问该消息");
        }
        return message;
    }

    private MessageVO toVO(Message message) {
        MessageVO vo = new MessageVO();
        vo.setId(message.getId());
        vo.setType(message.getType());
        vo.setTitle(message.getTitle());
        vo.setContent(message.getContent());
        vo.setRelatedId(message.getRelatedId());
        vo.setRelatedType(message.getRelatedType());
        vo.setIsRead(message.getIsRead());
        vo.setCreateTime(message.getCreateTime() != null ? message.getCreateTime().format(FORMATTER) : null);
        return vo;
    }
}
