package com.abatalev.demo.etcd.utils;

import static org.junit.Assert.assertEquals;

import com.abatalev.demo.etcd.helper.EtcdHelper;
import io.micrometer.observation.ObservationRegistry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LeaderExecutorTest {

    private static Logger log = LoggerFactory.getLogger(LeaderExecutorTest.class);

    static final EtcdHelper helper = new EtcdHelper();

    @AfterAll
    static void after() {
        helper.stop();
        log.info("etcd killed");
    }

    @Test
    void checkRunAsLeader() throws Exception {
        log.info("checkRunAsLeader -- started");
        AtomicInteger counter = new AtomicInteger(0);
        longRunAsLeader("run 1", counter);
        longRunAsLeader("run 2", counter);

        ExecutorService threadpool = Executors.newFixedThreadPool(2);
        threadpool.submit(() -> longRunAsLeader("run 3", counter));
        threadpool.submit(() -> longRunAsLeader("run 4", counter));
        threadpool.shutdown();
        threadpool.awaitTermination(3, TimeUnit.SECONDS);
        threadpool.shutdownNow();
        log.info("checkRunAsLeader -- threadpool terminated");
        assertEquals(3, counter.get());
    }

    private void longRunAsLeader(String msg, AtomicInteger counter) {
        try {
            new LeaderExecutor(
                            helper.getEtcdEndpoint(),
                            "leader",
                            () -> longRun(msg, counter),
                            ObservationRegistry.create())
                    .execute();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    private void longRun(String msg, AtomicInteger counter) {
        sleep();
        log.info(msg);
        counter.addAndGet(1);
        sleep();
    }

    private void sleep() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            log.warn(e.getMessage());
        }
    }
}
