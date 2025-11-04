package com.abatalev.demo.etcd.service;

import static io.micrometer.observation.Observation.createNotStarted;

import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.annotation.Observed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class StatisticService {

    private static final Logger log = LoggerFactory.getLogger(StatisticService.class);
    private final ObservationRegistry registry;

    StatisticService(ObservationRegistry registry) {
        this.registry = registry;
    }

    @Observed(name = "printStatistic", contextualName = "printStatistic")
    public void printStatistic() {
        createNotStarted("printStatisticX", registry).observe(() -> {
            log.info("printStatistic");
        });
    }
}
