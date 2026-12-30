package com.geekive.goviz.collect;

import javax.sql.DataSource;

import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.geekive.goviz.mapper.BusinessMapper;
import com.geekive.goviz.mapper.FilterMapper;
import com.geekive.goviz.mapper.NoticeMapper;
import com.geekive.goviz.mapper.PlanMapper;

public final class ManualCollection {

	private ManualCollection() {
	}

	// 수동 실행에서는 웹 서버나 스케줄러를 기동하지 않는다.
	public static CollectionStore store(DataSource source) throws Exception {
		var factory = new SqlSessionFactoryBean();
		factory.setDataSource(source);
		factory.setMapperLocations(
				new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/**/*.xml"));
		var session = new SqlSessionTemplate(factory.getObject());

		return new CollectionStore(session.getMapper(BusinessMapper.class), session.getMapper(FilterMapper.class),
				session.getMapper(NoticeMapper.class), session.getMapper(PlanMapper.class),
				new TransactionTemplate(new DataSourceTransactionManager(source)));
	}
}
