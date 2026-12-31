package com.geekive.goviz.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProfileMapper {
	String accountUid(@Param("email") String email);
	int rename(@Param("email") String email, @Param("name") String name);
}
