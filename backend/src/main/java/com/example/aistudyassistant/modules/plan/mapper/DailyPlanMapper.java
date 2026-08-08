package com.example.aistudyassistant.modules.plan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aistudyassistant.modules.plan.entity.DailyPlan;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DailyPlanMapper extends BaseMapper<DailyPlan> {
}
