package com.geekive.goviz.mapper;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PromptMapper {
	record Stored(String content, String optionsJson) {}
	Stored read();
	Stored lock();
	int save(Stored data);
}
