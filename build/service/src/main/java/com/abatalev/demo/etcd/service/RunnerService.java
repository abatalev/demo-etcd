package com.abatalev.demo.etcd.service;

import static io.micrometer.observation.Observation.createNotStarted;

import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.annotation.Observed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RunnerService {

    private static final Logger log = LoggerFactory.getLogger(RunnerService.class);
    private final ObservationRegistry registry;

    RunnerService(ObservationRegistry registry) {
        this.registry = registry;
    }

    @Observed(name = "periodicalJob", contextualName = "periodicalJob")
    void periodicalJob() {
        createNotStarted("periodicalJobX", registry).observe(() -> {
            log.info("periodicalRun started");
        });
    }
}
