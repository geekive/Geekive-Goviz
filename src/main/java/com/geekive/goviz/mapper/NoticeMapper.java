package com.geekive.goviz.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NoticeMapper {

	Map<String, Object> preview(Map<String, String> params);

	List<Map<String, Object>> discover(Map<String, Object> params);

	List<Map<String, Object>> favoriteStages(Map<String, Object> params);

	String favoriteTarget(Map<String, Object> params);

	int count(Map<String, Object> params);

	List<Map<String, Object>> list(Map<String, Object> params);

	Map<String, Object> metrics(Map<String, String> patterns);

	List<Map<String, Object>> days(Map<String, String> patterns);

	List<Map<String, Object>> soon(Map<String, String> patterns);

	List<Map<String, Object>> candidates(Map<String, String> patterns);

	List<Map<String, Object>> detail(@Param("no") String no);

	List<String> existing(@Param("numbers") java.util.Set<String> numbers);

	int upsert(@Param("rows") List<Map<String, String>> rows);
}
