package com.geekive.goviz.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SettingsMapper {
	enum Topic { ALL, SPEC, BID, DUE }
	record MailPreferences(boolean spec, boolean bid, boolean due) {}

	MailPreferences mailPreferences(@Param("email") String email);
	int setMail(@Param("email") String email, @Param("topic") Topic topic, @Param("enabled") boolean enabled);
	boolean canNotify(@Param("account") String account, @Param("business") String business,
			@Param("topic") Topic topic);
	boolean isAdmin(@Param("email") String email);
	boolean collectionEnabled();
	int setCollection(@Param("email") String email, @Param("enabled") boolean enabled);
	int claimCollection(@Param("slot") long slot);
}
