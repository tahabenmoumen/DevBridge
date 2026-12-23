package com.devbridge.remote;

import java.rmi.registry.LocateRegistry;

public final class DevBridgeRmiClient {

    private DevBridgeRmiClient() {
    }

    public static DevBridgeRemoteService connect() {
        String host = System.getProperty("devbridge.rmi.host", "localhost");
        int port = Integer.getInteger("devbridge.rmi.port", DevBridgeRmiServer.DEFAULT_PORT);
        try {
            return (DevBridgeRemoteService) LocateRegistry.getRegistry(host, port)
                    .lookup(DevBridgeRmiServer.BINDING_NAME);
        } catch (Exception e) {
            throw new IllegalStateException("DevBridge RMI backend is unavailable.", e);
        }
    }
}
