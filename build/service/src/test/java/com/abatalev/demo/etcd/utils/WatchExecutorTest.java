package com.abatalev.demo.etcd.utils;

import static org.junit.Assert.assertEquals;

import com.abatalev.demo.etcd.helper.EtcdHelper;
import io.micrometer.observation.ObservationRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WatchExecutorTest {

    private static Logger log = LoggerFactory.getLogger(WatchExecutorTest.class);

    static final EtcdHelper helper = new EtcdHelper();

    @AfterAll
    static void after() {
        helper.stop();
    }

    @Test
    void checkGlobalValue() throws Exception {
        AtomicInteger counter = new AtomicInteger(0);
        newEtcdUtils().putKey("a", "A");
        WatchExecutor watcher = new WatchExecutor(
                helper.getEtcdEndpoint(),
                "a",
                "A",
                () -> {
                    log.info("started");
                    counter.addAndGet(1);
                },
                ObservationRegistry.NOOP);
        Thread.sleep(2000);
        watcher.execute();
        newEtcdUtils().putKey("a", "P");
        Thread.sleep(2000);
        watcher.execute();
        newEtcdUtils().putKey("a", "A");
        Thread.sleep(2000);
        watcher.execute();
        assertEquals(1, counter.get());
    }

    private EtcdUtils newEtcdUtils() {
        return new EtcdUtils(helper.getEtcdEndpoint());
    }
}
