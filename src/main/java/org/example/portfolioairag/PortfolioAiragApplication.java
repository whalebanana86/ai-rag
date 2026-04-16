package org.example.portfolioairag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class PortfolioAiragApplication {

  public static void main(String[] args) {
    SpringApplication.run(PortfolioAiragApplication.class, args);
  }

}
