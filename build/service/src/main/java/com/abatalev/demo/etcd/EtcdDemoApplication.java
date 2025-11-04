package com.abatalev.demo.etcd;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EtcdDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(EtcdDemoApplication.class);
    }
}
