package com.geekive.goviz.mapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PreSpecMapper {

	record Plan(String uid, String no, String title, String agency, BigDecimal amount, LocalDate since) {}

	record Spec(String uid, String no, String planUid, String matchType, LocalDateTime registeredAt, int fileCount,
			String title, String agency, BigDecimal amount, LocalDateTime opinionEnd, String files, String refPlan) {}

	record ClassificationInput(String uid, String no, String planUid, String title, String agency,
			String files, String revision) {}

	List<ClassificationInput> pendingClassification(@Param("after") String after, @Param("limit") int limit);

	record Sample(String no, String title, String agency, BigDecimal amount, String ref, String answer) {}

	List<Sample> samples();

	void predict(@Param("no") String no, @Param("uid") String uid, @Param("method") String method);


	List<Plan> targets();

	void upsert(@Param("rows") List<Spec> rows);

	void checked(@Param("plans") List<Plan> plans, @Param("at") LocalDateTime at);
}
