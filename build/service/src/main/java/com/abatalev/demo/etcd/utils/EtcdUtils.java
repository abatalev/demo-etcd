package com.abatalev.demo.etcd.utils;

import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.Client;
import io.etcd.jetcd.KV;
import io.etcd.jetcd.Lease;
import io.etcd.jetcd.Lock;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.support.Observers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class EtcdUtils {

    private String[] etcdEndpoints;

    public EtcdUtils(String endpoints) {
        this.etcdEndpoints = endpoints.split(",");
    }

    public void putKey(String key, String value) throws Exception {
        try (Client client = Client.builder()
                .endpoints(etcdEndpoints)
                .connectTimeout(Duration.ofSeconds(2))
                .build()) {
            KV kvClient = client.getKVClient();
            kvClient.put(
                            ByteSequence.from(key, StandardCharsets.UTF_8),
                            ByteSequence.from(value, StandardCharsets.UTF_8))
                    .get();
        }
    }

    public String getKey(String key) throws Exception {
        try (Client client = Client.builder()
                .endpoints(etcdEndpoints)
                .connectTimeout(Duration.ofSeconds(2))
                .build()) {
            KV kvClient = client.getKVClient();
            return kvClient.get(ByteSequence.from(key, StandardCharsets.UTF_8))
                    .get()
                    .getKvs()
                    .get(0)
                    .getValue()
                    .toString();
        }
    }

    public void lock(String lockName, Runnable runnable) throws Exception {
        ByteSequence lockByteSequence = ByteSequence.from(lockName, StandardCharsets.UTF_8);
        try (Client client = Client.builder()
                .endpoints(etcdEndpoints)
                .connectTimeout(Duration.ofSeconds(2))
                .build()) {
            try (Lease leaseClient = client.getLeaseClient()) {
                long leaseId = leaseClient.grant(2).get().getID();
                leaseClient.keepAlive(
                        leaseId, Observers.<LeaseKeepAliveResponse>builder().build());
                try (Lock lockClient = client.getLockClient()) {
                    lockClient.lock(lockByteSequence, leaseId);
                    try {
                        runnable.run();
                    } finally {
                        lockClient.unlock(lockByteSequence);
                        leaseClient.revoke(leaseId).get();
                    }
                }
            }
        }
    }
}
