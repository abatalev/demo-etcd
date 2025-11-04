package com.abatalev.demo.etcd.service;

import com.abatalev.demo.etcd.utils.LeaderExecutor;
import com.abatalev.demo.etcd.utils.WatchExecutor;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.annotation.Observed;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ScheduleService {

    private LeaderExecutor statisticExecutor;
    private WatchExecutor periodicalJobExecutor;

    @Autowired
    public ScheduleService(
            @Value("${etcd.endpoints}") String etcdEndpoints,
            @Value("${app.group}") String groupName,
            StatisticService statisticService,
            RunnerService runnerService,
            ObservationRegistry registry) {
        this.periodicalJobExecutor =
                new WatchExecutor(etcdEndpoints, groupName, "active", runnerService::periodicalJob, registry);
        this.statisticExecutor =
                new LeaderExecutor(etcdEndpoints, "printStatistic", statisticService::printStatistic, registry);
    }

    @Scheduled(cron = "1 * * * * *")
    @Observed(name = "startPrintStatistic", contextualName = "startPrintStatistic")
    public void startPrintStatistic() throws Exception {
        statisticExecutor.execute();
    }

    @Scheduled(fixedDelay = 4000)
    @Observed(name = "periodicalRun", contextualName = "periodicalRun")
    void periodicalRun() throws Exception {
        periodicalJobExecutor.execute();
    }
}
