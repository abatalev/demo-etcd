package com.abatalev.demo.etcd.helper;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

public class EtcdHelper {
    GenericContainer<?> etcdContainer;
    String etcdEndpoint;

    public EtcdHelper() {
        etcdContainer = new GenericContainer<>( // TODO
                        DockerImageName.parse("quay.io/coreos/etcd:v3.6.5"))
                .withExposedPorts(2379) // Expose the client port
                .withCommand(
                        "etcd",
                        "-advertise-client-urls=http://0.0.0.0:2379",
                        "-listen-client-urls=http://0.0.0.0:2379",
                        "--data-dir=/etcd");
        etcdContainer.start();
        etcdEndpoint = String.format("http://%s:%d", etcdContainer.getHost(), etcdContainer.getMappedPort(2379));
    }

    public String getEtcdEndpoint() {
        return etcdEndpoint;
    }

    public void stop() {
        etcdContainer.stop();
    }
}
