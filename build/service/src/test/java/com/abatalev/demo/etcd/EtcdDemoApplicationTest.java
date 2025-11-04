package com.abatalev.demo.etcd;

import com.abatalev.demo.etcd.helper.EtcdHelper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class EtcdDemoApplicationTest {

    static EtcdHelper helper;

    @AfterAll
    static void after() {
        helper.stop();
    }

    @BeforeAll
    static void init() {
        helper = new EtcdHelper();

        System.setProperty("OTLP_HOST", "otlp.example.com");
        System.setProperty("OTLP_DISABLED", "true");
        System.setProperty("ETCD_ENDPOINTS", helper.getEtcdEndpoint());
    }

    @Test
    void checkLoadContext() {}
}
