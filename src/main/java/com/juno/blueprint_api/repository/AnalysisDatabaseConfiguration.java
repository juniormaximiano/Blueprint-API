package com.juno.blueprint_api.repository;

import org.h2.jdbcx.JdbcConnectionPool;
import org.h2.tools.RunScript;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

@Configuration(proxyBeanMethods = false)
class AnalysisDatabaseConfiguration {
    @Bean(destroyMethod = "dispose")
    JdbcConnectionPool analysisDataSource(
            @Value("${blueprint.storage.url:jdbc:h2:file:./data/blueprint}") String url,
            @Value("classpath:db/analysis-schema.sql") Resource schema) {
        var pool = JdbcConnectionPool.create(url, "sa", "");
        try (var connection = pool.getConnection();
             var script = new InputStreamReader(schema.getInputStream(), StandardCharsets.UTF_8)) {
            RunScript.execute(connection, script);
        } catch (SQLException | IOException exception) {
            pool.dispose();
            throw new IllegalStateException("Could not initialize analysis storage", exception);
        }
        return pool;
    }
}
