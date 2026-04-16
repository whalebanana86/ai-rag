package org.example.portfolioairag.infrastructure.config;

import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.Assert;

@Configuration
@ConditionalOnProperty(name = "app.rag.provider.mode", havingValue = "live")
public class LiveDataSourceConfig {

  @Bean
  DataSource dataSource(Environment environment) {
    String url = environment.getProperty("spring.datasource.url");
    String username = environment.getProperty("spring.datasource.username");
    String password = environment.getProperty("spring.datasource.password");

    Assert.hasText(url, "spring.datasource.url must be configured when app.rag.provider.mode=live");
    Assert.hasText(username, "spring.datasource.username must be configured when app.rag.provider.mode=live");

    return DataSourceBuilder.create()
        .url(url)
        .username(username)
        .password(password)
        .driverClassName("org.postgresql.Driver")
        .build();
  }
}
