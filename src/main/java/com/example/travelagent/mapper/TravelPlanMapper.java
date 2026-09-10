package com.example.travelagent.mapper;

import com.example.travelagent.domain.entity.TravelPlanEntity;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

public interface TravelPlanMapper {
    int insert(TravelPlanEntity plan);
    int update(TravelPlanEntity plan);
    Optional<TravelPlanEntity> findById(@Param("id") Long id);
}
