package com.abatalev.demo.etcd.utils;

import static io.micrometer.observation.Observation.createNotStarted;

import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.Client;
import io.etcd.jetcd.watch.WatchEvent;
import io.etcd.jetcd.watch.WatchEvent.EventType;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WatchExecutor {
    private static final Logger log = LoggerFactory.getLogger(WatchExecutor.class);
    final AtomicReference<String> ref = new AtomicReference<>();
    private Runnable runnable;
    private String activeValue;
    private final ObservationRegistry registry;

    public WatchExecutor(
            String etcdEndpoints, String keyName, String activeValue, Runnable runnable, ObservationRegistry registry) {
        this.runnable = runnable;
        this.activeValue = activeValue;
        this.registry = registry;
        Client client = Client.builder()
                .endpoints(etcdEndpoints.split(","))
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        log.info("watch {}", keyName);
        client.getWatchClient().watch(ByteSequence.from(keyName, StandardCharsets.UTF_8), response -> {
            createNotStarted("watchEvent", registry).observe(() -> {
                for (WatchEvent event : response.getEvents()) {
                    if (event.getEventType() == EventType.PUT) {
                        ref.set(event.getKeyValue().getValue().toString());
                        log.info(
                                "watch event {}", event.getKeyValue().getValue().toString());
                    }
                }
            });
        });
    }

    public void execute() throws Exception {
        Observation observation = createNotStarted("Execute", registry).start();
        try (var ignored = observation.openScope()) {
            if (!activeValue.equals(ref.get())) {
                log.info("{} != {}. Skipped", activeValue, ref.get());
                return;
            }
            log.info("{} == {}. Execute", activeValue, ref.get());
            runnable.run();
        } catch (Exception o_O) {
            observation.error(o_O);
            throw o_O;
        } finally {
            observation.stop();
        }
    }
}
