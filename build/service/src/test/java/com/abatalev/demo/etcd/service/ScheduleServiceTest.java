package com.abatalev.demo.etcd.service;

import static io.micrometer.observation.Observation.createNotStarted;
import static org.junit.Assert.assertEquals;

import com.abatalev.demo.etcd.helper.EtcdHelper;
import com.abatalev.demo.etcd.helper.TestObservationHandler;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.aop.ObservedAspect;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

public class ScheduleServiceTest {

    private static final Logger log = LoggerFactory.getLogger(ScheduleServiceTest.class);

    static final EtcdHelper helper = new EtcdHelper();

    @AfterAll
    static void after() {
        helper.stop();
        log.info("etcd killed");
    }

    @Test
    void testStartPrintStatisticWithoutObservation() {
        ObservationRegistry registry = ObservationRegistry.NOOP;
        TestObservationHandler handler = callStartPrintStatistic(registry);
        if (handler.getSpanCount() != 0) {
            handler.showSpans();
        }
        assertEquals(0, handler.getSpanCount());
    }

    @Test
    void testStartPrintStatisticWithObservation() {
        ObservationRegistry registry = ObservationRegistry.create();
        TestObservationHandler handler = callStartPrintStatistic(registry);
        if (handler.getSpanCount() != 6) {
            handler.showSpans();
        }
        assertEquals(6, handler.getSpanCount());
    }

    @Test
    void testPeriodicalRunWithoutObservation() {
        ObservationRegistry registry = ObservationRegistry.NOOP;
        TestObservationHandler handler = callPeriodicalRun(registry);
        if (handler.getSpanCount() != 0) {
            handler.showSpans();
        }
        assertEquals(0, handler.getSpanCount());
    }

    @Test
    void testPeriodicalRunWithObservation() {
        ObservationRegistry registry = ObservationRegistry.create();
        TestObservationHandler handler = callPeriodicalRun(registry);
        if (handler.getSpanCount() != 3) {
            handler.showSpans();
        }
        assertEquals(3, handler.getSpanCount());
    }

    private TestObservationHandler callStartPrintStatistic(ObservationRegistry registry) {
        TestObservationHandler handler = new TestObservationHandler();
        registry.observationConfig().observationHandler(handler);
        ScheduleService service = getScheduleService(registry);
        createNotStarted("testStartPrintStatistic", registry).observe(() -> {
            try {
                service.startPrintStatistic();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        return handler;
    }

    private TestObservationHandler callPeriodicalRun(ObservationRegistry registry) {
        TestObservationHandler handler = new TestObservationHandler();
        registry.observationConfig().observationHandler(handler);
        ScheduleService service = getScheduleService(registry);
        createNotStarted("testPeriodicalRun", registry).observe(() -> {
            try {
                service.periodicalRun();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        return handler;
    }

    private ScheduleService getScheduleService(ObservationRegistry registry) {
        AspectJProxyFactory pfStatisticService = new AspectJProxyFactory(new StatisticService(registry));
        pfStatisticService.addAspect(new ObservedAspect(registry));

        AspectJProxyFactory pfRunnerService = new AspectJProxyFactory(new RunnerService(registry));
        pfRunnerService.addAspect(new ObservedAspect(registry));

        AspectJProxyFactory pfScheduleService = new AspectJProxyFactory(new ScheduleService(
                helper.getEtcdEndpoint(),
                "group1", //
                pfStatisticService.getProxy(),
                pfRunnerService.getProxy(),
                registry));
        pfScheduleService.addAspect(new ObservedAspect(registry));
        return pfScheduleService.getProxy();
    }
}
