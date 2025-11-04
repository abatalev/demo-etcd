package com.abatalev.demo.etcd.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.abatalev.demo.etcd.helper.EtcdHelper;
import com.abatalev.demo.etcd.helper.TestObservationHandler;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.aop.ObservedAspect;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

public class StatisticServiceTest {

    private static final Logger log = LoggerFactory.getLogger(StatisticServiceTest.class);

    static final EtcdHelper helper = new EtcdHelper();

    @AfterAll
    static void after() {
        helper.stop();
        log.info("etcd killed");
    }

    @Test
    void testPrintStatistic() {
        ObservationRegistry registry = ObservationRegistry.create();
        TestObservationHandler handler = new TestObservationHandler();
        registry.observationConfig().observationHandler(handler);

        StatisticService service = getStatisticService(registry);

        assertDoesNotThrow(() -> service.printStatistic());

        if (handler.getSpanCount() != 2) {
            handler.showSpans();
        }
        assertEquals(2, handler.getSpanCount());
    }

    private StatisticService getStatisticService(ObservationRegistry registry) {
        AspectJProxyFactory pfStatisticService = new AspectJProxyFactory(new StatisticService(registry));
        pfStatisticService.addAspect(new ObservedAspect(registry));

        return pfStatisticService.getProxy();
    }
}
