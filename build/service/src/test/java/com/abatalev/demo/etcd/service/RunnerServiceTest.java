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

public class RunnerServiceTest {

    private static final Logger log = LoggerFactory.getLogger(RunnerServiceTest.class);

    static final EtcdHelper helper = new EtcdHelper();

    @AfterAll
    static void after() {
        helper.stop();
        log.info("etcd killed");
    }

    @Test
    void testPeriodicalJob() {
        ObservationRegistry registry = ObservationRegistry.create();
        TestObservationHandler handler = new TestObservationHandler();
        registry.observationConfig().observationHandler(handler);

        RunnerService service = getRunnerService(registry);

        assertDoesNotThrow(() -> service.periodicalJob());

        if (handler.getSpanCount() != 2) {
            handler.showSpans();
        }
        assertEquals(2, handler.getSpanCount());
    }

    private RunnerService getRunnerService(ObservationRegistry registry) {
        AspectJProxyFactory pfRunnerService = new AspectJProxyFactory(new RunnerService(registry));
        pfRunnerService.addAspect(new ObservedAspect(registry));

        return pfRunnerService.getProxy();
    }
}
