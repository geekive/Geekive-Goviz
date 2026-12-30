package com.geekive.goviz.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BusinessMapper {

	void ensure(@Param("source") String source, @Param("rows") List<Map<String, String>> rows);
}
