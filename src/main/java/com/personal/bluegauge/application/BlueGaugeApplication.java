package com.personal.bluegauge.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication(scanBasePackages = "com.personal.bluegauge")
@EnableFeignClients(basePackages = "com.personal.bluegauge")
public class BlueGaugeApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlueGaugeApplication.class, args);
    }

}
