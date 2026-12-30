package com.geekive.goviz.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PlanMapper {

	int count(Map<String, Object> params);

	List<Map<String, Object>> list(Map<String, Object> params);

	int upsert(@Param("rows") List<Map<String, String>> rows);
}
