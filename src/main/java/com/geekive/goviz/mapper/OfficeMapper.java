package com.geekive.goviz.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OfficeMapper {
	record Company(String name, String businessNo, String ceo, String address, LocalDate founded,
			String size, Long sales, Integer headcount, String grade, long revision) {}
	record Credential(String id, String kind, String title, String code, String issuer, String certNo,
			LocalDate issued, LocalDate expires, long revision) {}
	record Performance(String id, String title, String client, String workType, Long amount,
			LocalDate started, LocalDate completed, long revision) {}

	boolean manager(@Param("email") String email);
	List<Map<String,Object>> members();
	int changeMember(@Param("id") String id, @Param("version") long version,
			@Param("from") String from, @Param("status") String status, @Param("role") String role);
	Map<String,Object> company();
	int createCompany(Company data);
	int updateCompany(Company data);
	List<Map<String,Object>> credentials();
	int addCredential(Credential data);
	int updateCredential(Credential data);
	int removeCredential(@Param("id") String id, @Param("revision") long revision);
	List<Map<String,Object>> performances();
	int addPerformance(Performance data);
	int updatePerformance(Performance data);
	int removePerformance(@Param("id") String id, @Param("revision") long revision);
}
