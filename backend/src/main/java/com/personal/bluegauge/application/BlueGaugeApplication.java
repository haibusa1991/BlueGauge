package com.personal.bluegauge.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.personal.bluegauge")
@EnableFeignClients(basePackages = "com.personal.bluegauge")
@EnableJpaRepositories(basePackages = "com.personal.bluegauge.persistence.repositories")
@EntityScan(basePackages = "com.personal.bluegauge.persistence.entities")
@EnableAsync
@EnableScheduling
public class BlueGaugeApplication {

    static void main(String[] args) {
        SpringApplication.run(BlueGaugeApplication.class, args);
    }

}
