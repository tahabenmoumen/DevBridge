package com.devbridge.remote;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.concurrent.CountDownLatch;

public final class DevBridgeRmiServer {

    public static final String BINDING_NAME = "DevBridgeRemoteService";
    public static final int DEFAULT_PORT = 1099;

    private DevBridgeRmiServer() {
    }

    public static void main(String[] args) {
        int port = Integer.getInteger("devbridge.rmi.port", DEFAULT_PORT);
        try {
            Registry registry = createOrReuseRegistry(port);
            registry.rebind(BINDING_NAME, new DevBridgeRemoteServiceImpl());
            System.out.println("DevBridge RMI backend ready on port " + port + " as " + BINDING_NAME);
            new CountDownLatch(1).await();
        } catch (Exception e) {
            System.err.println("Could not start DevBridge RMI backend: " + e.getMessage());
            e.printStackTrace(System.err);
        }
    }

    private static Registry createOrReuseRegistry(int port) throws Exception {
        try {
            Registry registry = LocateRegistry.getRegistry(port);
            registry.list();
            return registry;
        } catch (Exception ignored) {
            return LocateRegistry.createRegistry(port);
        }
    }
}
