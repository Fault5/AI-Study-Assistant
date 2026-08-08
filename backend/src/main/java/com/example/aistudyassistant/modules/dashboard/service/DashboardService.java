package com.example.aistudyassistant.modules.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.config.CacheConfig;
import com.example.aistudyassistant.modules.achievement.entity.UserAchievement;
import com.example.aistudyassistant.modules.achievement.mapper.AchievementMapper;
import com.example.aistudyassistant.modules.achievement.mapper.UserAchievementMapper;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.mapper.AiModelConfigMapper;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.dashboard.dto.AdminDashboardResponse;
import com.example.aistudyassistant.modules.dashboard.dto.DailyCount;
import com.example.aistudyassistant.modules.dashboard.dto.KnowledgeRadarItem;
import com.example.aistudyassistant.modules.dashboard.dto.StudentDashboardResponse;
import com.example.aistudyassistant.modules.dashboard.dto.SubjectCount;
import com.example.aistudyassistant.modules.dashboard.dto.TeacherClassSummaryRow;
import com.example.aistudyassistant.modules.dashboard.dto.TeacherDashboardResponse;
import com.example.aistudyassistant.modules.document.mapper.DocumentRecordMapper;
import com.example.aistudyassistant.modules.exercise.entity.ExerciseRecord;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.message.entity.Message;
import com.example.aistudyassistant.modules.message.mapper.MessageMapper;
import com.example.aistudyassistant.modules.points.entity.LevelConfig;
import com.example.aistudyassistant.modules.points.entity.Points;
import com.example.aistudyassistant.modules.points.mapper.LevelConfigMapper;
import com.example.aistudyassistant.modules.points.mapper.PointsMapper;
import com.example.aistudyassistant.modules.studyclass.entity.ClassMember;
import com.example.aistudyassistant.modules.studyclass.entity.StudyClass;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassMemberMapper;
import com.example.aistudyassistant.modules.studyclass.mapper.StudyClassMapper;
import com.example.aistudyassistant.modules.studyrecord.dto.DailyCountRow;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.summary.entity.StudySummary;
import com.example.aistudyassistant.modules.summary.mapper.StudySummaryMapper;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import com.example.aistudyassistant.modules.user.mapper.UserQueryMapper;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private static final String QA_CHAT_BIZ_TYPE = "QA_CHAT";
    private static final String DOCUMENT_SUMMARY_BIZ_TYPE = "DOCUMENT_SUMMARY";

    private final StudyRecordMapper studyRecordMapper;
    private final ExerciseRecordMapper exerciseRecordMapper;
    private final DocumentRecordMapper documentRecordMapper;
    private final StudySummaryMapper summaryMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final SysUserMapper sysUserMapper;
    private final AiModelConfigMapper aiModelConfigMapper;
    private final PointsMapper pointsMapper;
    private final LevelConfigMapper levelConfigMapper;
    private final UserAchievementMapper userAchievementMapper;
    private final AchievementMapper achievementMapper;
    private final MessageMapper messageMapper;
    private final StudyClassMapper studyClassMapper;
    private final ClassMemberMapper classMemberMapper;
    private final UserQueryMapper userQueryMapper;
    private final StudyRecordService studyRecordService;
    private final AiClientService aiClientService;

    public DashboardService(StudyRecordMapper studyRecordMapper,
                            ExerciseRecordMapper exerciseRecordMapper,
                            DocumentRecordMapper documentRecordMapper,
                            StudySummaryMapper summaryMapper,
                            WrongQuestionMapper wrongQuestionMapper,
                            SysUserMapper sysUserMapper,
                            AiModelConfigMapper aiModelConfigMapper,
                            PointsMapper pointsMapper,
                            LevelConfigMapper levelConfigMapper,
                            UserAchievementMapper userAchievementMapper,
                            AchievementMapper achievementMapper,
                            MessageMapper messageMapper,
                            StudyClassMapper studyClassMapper,
                            ClassMemberMapper classMemberMapper,
                            UserQueryMapper userQueryMapper,
                            StudyRecordService studyRecordService,
                            AiClientService aiClientService) {
        this.studyRecordMapper = studyRecordMapper;
        this.exerciseRecordMapper = exerciseRecordMapper;
        this.documentRecordMapper = documentRecordMapper;
        this.summaryMapper = summaryMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.sysUserMapper = sysUserMapper;
        this.aiModelConfigMapper = aiModelConfigMapper;
        this.pointsMapper = pointsMapper;
        this.levelConfigMapper = levelConfigMapper;
        this.userAchievementMapper = userAchievementMapper;
        this.achievementMapper = achievementMapper;
        this.messageMapper = messageMapper;
        this.studyClassMapper = studyClassMapper;
        this.classMemberMapper = classMemberMapper;
        this.userQueryMapper = userQueryMapper;
        this.studyRecordService = studyRecordService;
        this.aiClientService = aiClientService;
    }

    @Cacheable(value = CacheConfig.CACHE_STUDENT_DASHBOARD, key = "#userId")
    public StudentDashboardResponse getStudentDashboard(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime todayEnd = today.atTime(LocalTime.MAX);
        LocalDate trendStartDate = today.minusDays(6);
        LocalDateTime trendStart = trendStartDate.atStartOfDay();

        long todayQaCount = studyRecordMapper.selectCount(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getBizType, QA_CHAT_BIZ_TYPE)
                .ge(StudyRecord::getCreateTime, todayStart)
                .le(StudyRecord::getCreateTime, todayEnd));

        long totalExerciseCount = exerciseRecordMapper.selectCount(new LambdaQueryWrapper<ExerciseRecord>()
                .eq(ExerciseRecord::getUserId, userId)
                .isNotNull(ExerciseRecord::getPaperId));

        long unmasteredWrongCount = wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getMastered, 0));

        List<DailyCount> weeklyStudyTrend = buildDailyTrend(trendStartDate,
                studyRecordMapper.countDailyByUserId(userId, trendStart, todayEnd));
        List<SubjectCount> subjectExerciseDistribution = exerciseRecordMapper.countSubjectDistributionByUserId(userId, 5);

        long dueReviewCount = wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getMastered, 0)
                .isNotNull(WrongQuestion::getNextReviewDate)
                .le(WrongQuestion::getNextReviewDate, today));

        Points points = pointsMapper.selectOne(new LambdaQueryWrapper<Points>().eq(Points::getUserId, userId));
        int totalPoints = points != null ? points.getTotalPoints() : 0;
        int level = points != null ? points.getLevel() : 1;
        String levelTitle = "初学者";
        LevelConfig levelConfig = levelConfigMapper.selectOne(new LambdaQueryWrapper<LevelConfig>().eq(LevelConfig::getLevel, level));
        if (levelConfig != null) {
            levelTitle = levelConfig.getTitle();
        }

        long achievementCount = userAchievementMapper.selectCount(new LambdaQueryWrapper<UserAchievement>()
                .eq(UserAchievement::getUserId, userId));
        long unreadMessageCount = messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getIsRead, 0));

        List<DailyCount> weeklyExerciseTrend = buildDailyTrend(trendStartDate,
                exerciseRecordMapper.countDailyByUserId(userId, trendStart, todayEnd));
        List<KnowledgeRadarItem> knowledgeRadar = buildKnowledgeRadar(userId);
        int streakDays = studyRecordService.calculateConsecutiveDays(userId);
        boolean checkedInToday = studyRecordService.hasCheckedInOnDate(userId, today);

        LocalDate weekStartDate = today.with(java.time.DayOfWeek.MONDAY);
        LocalDate weekEndDate = weekStartDate.plusDays(6);
        long weeklyStudyMinutes = studyRecordMapper.sumDurationMinutesByUserIdAndDateRange(
                userId,
                weekStartDate.atStartOfDay(),
                weekEndDate.atTime(LocalTime.MAX));

        StudentDashboardResponse response = new StudentDashboardResponse();
        response.setTodayQaCount(todayQaCount);
        response.setTotalExerciseCount(totalExerciseCount);
        response.setUnmasteredWrongCount(unmasteredWrongCount);
        response.setDueReviewCount(dueReviewCount);
        response.setWeeklyStudyTrend(weeklyStudyTrend);
        response.setSubjectExerciseDistribution(subjectExerciseDistribution);
        response.setTotalPoints(totalPoints);
        response.setLevel(level);
        response.setLevelTitle(levelTitle);
        response.setAchievementCount((int) achievementCount);
        response.setUnreadMessageCount(unreadMessageCount);
        response.setWeeklyExerciseTrend(weeklyExerciseTrend);
        response.setKnowledgeRadar(knowledgeRadar);
        response.setStreakDays(streakDays);
        response.setCheckedInToday(checkedInToday);
        response.setWeeklyStudyMinutes((int) weeklyStudyMinutes);
        response.setActionItems(buildActionItems(checkedInToday, dueReviewCount, todayQaCount, weeklyStudyMinutes, unreadMessageCount));

        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        List<String> monthlyCheckInDates = studyRecordMapper.selectDistinctDaysByUserIdAndBizType(
                userId, StudyRecordService.DAILY_LOGIN_BIZ_TYPE,
                monthStart.atStartOfDay(), monthEnd.atTime(LocalTime.MAX));
        response.setMonthlyCheckInDates(monthlyCheckInDates);

        return response;
    }

    private List<StudentDashboardResponse.ActionItem> buildActionItems(boolean checkedInToday,
                                                                      long dueReviewCount,
                                                                      long todayQaCount,
                                                                      long weeklyStudyMinutes,
                                                                      long unreadMessageCount) {
        List<StudentDashboardResponse.ActionItem> items = new ArrayList<>();

        if (!checkedInToday) {
            items.add(buildActionItem("先完成今日打卡", "完成打卡后可以延续连续学习天数，并同步刷新首页学习状态。", "立即打卡", "/student/dashboard", "primary", "📍"));
        }
        if (dueReviewCount > 0) {
            items.add(buildActionItem("优先复习待回顾错题", "今天还有 " + dueReviewCount + " 道错题待复习，先巩固薄弱点更容易看到提升。", "去复习", "/student/wrong", "warning", "📚"));
        }
        if (todayQaCount == 0) {
            items.add(buildActionItem("向 AI 发起一次提问", "从一个不会的知识点开始，把疑问快速转成可练习的学习任务。", "去提问", "/student/qa", "primary", "🤖"));
        }
        if (weeklyStudyMinutes < 120) {
            items.add(buildActionItem("补一组练习保持节奏", "本周学习时长还不高，做一组练习更容易把理解转化为得分能力。", "去练习", "/student/exercise", "success", "📝"));
        }
        if (unreadMessageCount > 0) {
            items.add(buildActionItem("查看未读消息", "你还有 " + unreadMessageCount + " 条未读通知，先确认老师或系统提醒。", "查看消息", "/student/message", "default", "🔔"));
        }
        if (items.size() < 3) {
            items.add(buildActionItem("整理今天的学习收获", "把今天的练习、提问和复习沉淀成总结，后续回看会更轻松。", "写总结", "/student/summary", "success", "📊"));
        }
        return items.stream().limit(3).toList();
    }

    private StudentDashboardResponse.ActionItem buildActionItem(String title,
                                                                String description,
                                                                String buttonText,
                                                                String path,
                                                                String tone,
                                                                String icon) {
        StudentDashboardResponse.ActionItem item = new StudentDashboardResponse.ActionItem();
        item.setTitle(title);
        item.setDescription(description);
        item.setButtonText(buttonText);
        item.setPath(path);
        item.setTone(tone);
        item.setIcon(icon);
        return item;
    }

    private List<KnowledgeRadarItem> buildKnowledgeRadar(Long userId) {
        return wrongQuestionMapper.selectKnowledgeRadarMetrics(userId).stream().map(row -> {
            int total = row.getTotalCount() == null ? 0 : row.getTotalCount().intValue();
            int mastered = row.getMasteredCount() == null ? 0 : row.getMasteredCount().intValue();
            double masterRate = total > 0 ? (double) (total - mastered) / total * 100 : 0;

            KnowledgeRadarItem item = new KnowledgeRadarItem();
            item.setSubjectName(row.getSubjectName());
            item.setTotalQuestions(total);
            item.setMasteredQuestions(mastered);
            item.setMasterRate(masterRate);
            return item;
        }).toList();
    }

    @Cacheable(value = CacheConfig.CACHE_ADMIN_DASHBOARD, key = "'global'")
    public AdminDashboardResponse getAdminDashboard() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);

        long totalUsers = sysUserMapper.selectCount(null);
        long studentCount = userQueryMapper.countByRoleCode("USER");
        long teacherCount = userQueryMapper.countByRoleCode("TEACHER");
        long adminCount = userQueryMapper.countByRoleCode("ADMIN");
        long enabledModels = aiModelConfigMapper.selectCount(new LambdaQueryWrapper<AiModelConfig>()
                .eq(AiModelConfig::getEnabled, 1));
        long todayQaCount = studyRecordMapper.selectCount(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getBizType, QA_CHAT_BIZ_TYPE)
                .ge(StudyRecord::getCreateTime, todayStart)
                .le(StudyRecord::getCreateTime, todayEnd));
        long todayExerciseCount = exerciseRecordMapper.selectCount(new LambdaQueryWrapper<ExerciseRecord>()
                .ge(ExerciseRecord::getCreateTime, todayStart)
                .le(ExerciseRecord::getCreateTime, todayEnd));
        long todayDocumentCount = studyRecordMapper.selectCount(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getBizType, DOCUMENT_SUMMARY_BIZ_TYPE)
                .ge(StudyRecord::getCreateTime, todayStart)
                .le(StudyRecord::getCreateTime, todayEnd));
        long todaySummaryCount = summaryMapper.selectCount(new LambdaQueryWrapper<StudySummary>()
                .ge(StudySummary::getCreateTime, todayStart)
                .le(StudySummary::getCreateTime, todayEnd));
        long totalQaCount = studyRecordMapper.selectCount(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getBizType, QA_CHAT_BIZ_TYPE));
        long totalExerciseCount = exerciseRecordMapper.selectCount(null);
        long totalDocumentCount = documentRecordMapper.selectCount(null);
        long totalSummaryCount = summaryMapper.selectCount(null);
        long activeUsersToday = studyRecordMapper.countDistinctUsersByDateRange(todayStart, todayEnd);
        long totalWrongQuestions = wrongQuestionMapper.selectCount(null);
        long totalClasses = studyClassMapper.selectCount(null);
        long totalClassMembers = studyClassMapper.sumMemberCount();
        long todayMessages = messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .ge(Message::getCreateTime, todayStart)
                .le(Message::getCreateTime, todayEnd));
        long totalMessages = messageMapper.selectCount(null);
        long totalAchievements = achievementMapper.selectCount(null);

        AdminDashboardResponse response = new AdminDashboardResponse();
        response.setTotalUsers(totalUsers);
        response.setStudentCount(studentCount);
        response.setTeacherCount(teacherCount);
        response.setAdminCount(adminCount);
        response.setEnabledModels(enabledModels);
        response.setTodayQaCount(todayQaCount);
        response.setTodayExerciseCount(todayExerciseCount);
        response.setTodayDocumentCount(todayDocumentCount);
        response.setTodaySummaryCount(todaySummaryCount);
        response.setTotalQaCount(totalQaCount);
        response.setTotalExerciseCount(totalExerciseCount);
        response.setTotalDocumentCount(totalDocumentCount);
        response.setTotalSummaryCount(totalSummaryCount);
        response.setActiveUsersToday(activeUsersToday);
        response.setTotalWrongQuestions(totalWrongQuestions);
        response.setTotalClasses(totalClasses);
        response.setTotalClassMembers(totalClassMembers);
        response.setTodayMessages(todayMessages);
        response.setTotalMessages(totalMessages);
        response.setTotalAchievements(totalAchievements);
        return response;
    }

    public TeacherDashboardResponse getTeacherDashboard(Long teacherId) {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);
        List<StudyClass> myClasses = studyClassMapper.selectList(
                new LambdaQueryWrapper<StudyClass>().eq(StudyClass::getCreatorId, teacherId));
        List<Long> myClassIds = myClasses.stream().map(StudyClass::getId).toList();

        long totalStudents = 0;
        long todayExercises = 0;
        long todayQaCount = 0;
        long todayActiveStudents = 0;
        long totalWrongQuestionsInClass = 0;
        List<TeacherDashboardResponse.ClassSummaryItem> classSummary = List.of();

        if (!myClassIds.isEmpty()) {
            totalStudents = classMemberMapper.selectCount(new LambdaQueryWrapper<ClassMember>().in(ClassMember::getClassId, myClassIds));
            todayExercises = classMemberMapper.countTodayExercisesByClassIds(myClassIds, todayStart, todayEnd);
            todayQaCount = classMemberMapper.countTodayQaByClassIds(myClassIds, todayStart, todayEnd);
            todayActiveStudents = classMemberMapper.countDistinctActiveStudentsByClassIds(myClassIds, todayStart, todayEnd);
            totalWrongQuestionsInClass = classMemberMapper.countWrongQuestionsByClassIds(myClassIds);
            classSummary = studyClassMapper.selectTeacherClassSummary(teacherId, todayStart, todayEnd).stream()
                    .map(this::toClassSummaryItem)
                    .toList();
        }

        TeacherDashboardResponse response = new TeacherDashboardResponse();
        response.setMyClassCount(myClasses.size());
        response.setTotalStudents(totalStudents);
        response.setTodayExercises(todayExercises);
        response.setTodayQaCount(todayQaCount);
        response.setTodayActiveStudents(todayActiveStudents);
        response.setTotalWrongQuestionsInClass(totalWrongQuestionsInClass);
        response.setClassSummary(classSummary);
        return response;
    }

    private TeacherDashboardResponse.ClassSummaryItem toClassSummaryItem(TeacherClassSummaryRow row) {
        TeacherDashboardResponse.ClassSummaryItem item = new TeacherDashboardResponse.ClassSummaryItem();
        item.setClassId(row.getClassId());
        item.setClassName(row.getClassName());
        item.setMemberCount(row.getMemberCount() == null ? 0 : row.getMemberCount());
        item.setTodayExercises(row.getTodayExercises() == null ? 0 : row.getTodayExercises());
        item.setTodayQaCount(row.getTodayQaCount() == null ? 0 : row.getTodayQaCount());
        item.setTotalWrongQuestions(row.getTotalWrongQuestions() == null ? 0 : row.getTotalWrongQuestions());
        return item;
    }

    public String generateStudyPlan(Long userId) {
        List<WrongQuestion> unmastered = wrongQuestionMapper.selectList(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getMastered, 0));

        Map<String, Long> bySubject = unmastered.stream()
                .collect(Collectors.groupingBy(WrongQuestion::getSubjectName, Collectors.counting()));

        int streakDays = studyRecordService.calculateConsecutiveDays(userId);

        StringBuilder prompt = new StringBuilder("请根据以下学习数据，生成一份个性化的本周学习计划（中文，300字以内）：\n\n");
        prompt.append("连续学习天数：").append(streakDays).append("天\n");
        prompt.append("未掌握错题分布：\n");
        bySubject.forEach((subject, count) ->
                prompt.append("  - ").append(subject).append(": ").append(count).append("题\n"));
        prompt.append("\n请给出每天的学习安排建议，包括复习错题、新练习、QA问答的时间分配。");

        try {
            return aiClientService.chat(prompt.toString());
        } catch (Exception e) {
            return "暂时无法生成学习计划，请稍后重试。";
        }
    }

    private List<DailyCount> buildDailyTrend(LocalDate startDate, List<DailyCountRow> rows) {
        Map<String, Long> countMap = new HashMap<>();
        rows.forEach(row -> countMap.put(row.getDay(), row.getCount() == null ? 0L : row.getCount()));

        return java.util.stream.IntStream.range(0, 7)
                .mapToObj(index -> {
                    LocalDate date = startDate.plusDays(index);
                    return new DailyCount(date.toString(), countMap.getOrDefault(date.toString(), 0L));
                })
                .toList();
    }
}
