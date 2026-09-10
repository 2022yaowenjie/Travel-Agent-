package com.example.travelagent.mapper;

import com.example.travelagent.domain.entity.TravelPlanItemEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TravelPlanItemMapper {
    int insert(TravelPlanItemEntity item);
    List<TravelPlanItemEntity> findByPlanId(@Param("planId") Long planId);
    int deleteByPlanId(@Param("planId") Long planId);
    int deleteByPlanIdAndDay(@Param("planId") Long planId, @Param("dayNumber") int dayNumber);
}
