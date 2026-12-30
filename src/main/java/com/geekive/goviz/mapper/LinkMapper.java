package com.geekive.goviz.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LinkMapper {

	record Target(String kind, String no) {}
	record Evidence(String plan, String spec, String notice) {}

	List<Target> earlyTargets(@Param("limit") int limit);
	void checked(@Param("target") Target target, @Param("status") String status);
	void remember(Evidence evidence);

	record Notice(String no, String ord, String plan, String spec) {}

	record Result(String no, String ord, String plan, String spec, String status) {}

	List<Notice> pending(@Param("limit") int limit);

	void record(Result result);

	List<String> missingPlans();

	List<String> missingSpecs();

	record Source(String uid, String kind, String master) {}
	record Edge(String leftUid, String rightUid) {}
	record Alias(String uid, String master) {}

	List<String> unregisteredSpecs();

	List<Source> sources();

	List<Edge> edges();

	void assign(@Param("changes") List<Alias> changes);

	void syncNotices();

	void syncSpecs();
	void snapshot();
}
