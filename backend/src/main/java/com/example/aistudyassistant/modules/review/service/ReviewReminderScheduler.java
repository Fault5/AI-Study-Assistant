package com.example.aistudyassistant.modules.review.service;

import com.example.aistudyassistant.modules.review.entity.ReviewTask;
import com.example.aistudyassistant.modules.review.mapper.ReviewTaskMapper;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReviewReminderScheduler {

    @Autowired
    private ReviewTaskService reviewTaskService;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private ReviewTaskMapper reviewTaskMapper;

    @Scheduled(cron = "0 0 8 * * ?")
    public void sendReminders() {
        reviewTaskService.sendReviewReminders();
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void generateDailyTasks() {
        sysUserMapper.selectList(null).forEach(user -> {
            reviewTaskService.generateReviewTasks(user.getId());
        });
    }
}
