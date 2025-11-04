package com.abatalev.demo.etcd.utils;

import static io.micrometer.observation.Observation.start;

import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.Client;
import io.etcd.jetcd.Election;
import io.etcd.jetcd.Lease;
import io.etcd.jetcd.election.CampaignResponse;
import io.etcd.jetcd.election.LeaderKey;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.support.Observers;
import io.micrometer.observation.Observation;
import io.micrometer.observation.Observation.Event;
import io.micrometer.observation.ObservationRegistry;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LeaderExecutor {
    private static final Logger log = LoggerFactory.getLogger(LeaderExecutor.class);
    private final String[] etcdEndpoints;
    private final String leaderName;
    private final Runnable runnable;
    private final ObservationRegistry registry;

    public LeaderExecutor(String etcdEndpoints, String leaderName, Runnable runnable, ObservationRegistry registry) {
        this.etcdEndpoints = etcdEndpoints.split(",");
        this.leaderName = leaderName;
        this.runnable = runnable;
        this.registry = registry;
    }

    public void execute() throws Exception {
        var observation = start("runAsLeader", registry).highCardinalityKeyValue("leaderName", leaderName);
        try (var ignored = observation.openScope()) {
            ByteSequence electionName = ByteSequence.from(leaderName, StandardCharsets.UTF_8);
            log.info("runAsLeader");
            try (Client client = getClient()) {
                try (Election electionClient = client.getElectionClient()) {
                    try {
                        ByteSequence value = getValue(electionClient, electionName);
                        log.info("leader {} already exists", value);
                        observation.event(Event.of("currentLeader", value.toString()));
                    } catch (ExecutionException ee) {
                        try (Lease leaseClient = client.getLeaseClient()) {
                            long leaseId = leaseClient.grant(2).get().getID();
                            leaseClient.keepAlive(
                                    leaseId,
                                    Observers.<LeaseKeepAliveResponse>builder().build());
                            runAsNewLeader(electionClient, electionName, leaseId);
                            leaseClient.revoke(leaseId).get();
                        }
                    }
                }
            }
        } catch (Exception o_O) {
            observation.error(o_O);
            throw o_O;
        } finally {
            observation.stop();
        }
    }

    private ByteSequence getValue(Election electionClient, ByteSequence electionName)
            throws InterruptedException, ExecutionException, TimeoutException {
        return electionClient
                .leader(electionName)
                .get(1, TimeUnit.SECONDS)
                .getKv()
                .getValue();
    }

    private void runAsNewLeader(Election electionClient, ByteSequence electionName, long leaseId) throws Exception {
        Observation observation = start("runAsNewLeader", registry);
        try (var ignored = observation.openScope()) {
            CampaignResponse campaignResponse;
            try {
                campaignResponse = campaign(electionClient, electionName, leaseId);
            } catch (TimeoutException e) {
                log.info("leader election timeout");
                try {
                    ByteSequence value = getValue(electionClient, electionName);
                    log.info("leader {} already exists", value);
                    observation.event(Event.of("currentLeader", value.toString()));
                    return;
                } catch (TimeoutException ee) {
                    throw ee;
                }
            }
            LeaderKey leaderKey = campaignResponse.getLeader();
            observation.event(Event.of("newLeader", leaderKey.getName().toString()));
            log.info("start runnable");
            runnable.run();
            log.info("finished runnable");

            electionClient.resign(campaignResponse.getLeader()).get(2, TimeUnit.SECONDS);
        } catch (Exception o_O) {
            observation.error(o_O);
            throw o_O;
        } finally {
            observation.stop();
        }
    }

    private Client getClient() {
        return Client.builder()
                .endpoints(etcdEndpoints)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    private CampaignResponse campaign(Election electionClient, ByteSequence electionName, long leaseId)
            throws InterruptedException, ExecutionException, TimeoutException {
        return electionClient
                .campaign(electionName, leaseId, ByteSequence.from(hostName(), StandardCharsets.UTF_8))
                .get(2, TimeUnit.SECONDS);
    }

    private String hostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return UUID.randomUUID().toString();
        }
    }
}
