package com.geekive.goviz.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FilterMapper {

	List<Map<String, Object>> list();

	List<Map<String, String>> active();

	int insert(Map<String, Object> filter);

	int update(Map<String, Object> filter);

	int delete(@Param("id") String id);
}
