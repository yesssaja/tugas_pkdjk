package com.p2pchat.util;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.UUID;

/**
 * Menyimpan informasi sesi node yang sedang aktif (nodeId, nama perangkat, port, IP lokal).
 */
public class Session {
    private static String nodeId = generateNodeId();
    private static String nodeName = "";
    private static int localPort = 5000;
    private static boolean active = false;

    private static String generateNodeId() {
        return "node_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    public static void start(String name, int port) {
        if (nodeId == null || nodeId.isEmpty()) {
            nodeId = generateNodeId();
        }
        nodeName = name;
        localPort = port;
        active = true;
    }

    public static void clear() {
        active = false;
    }

    public static String getNodeId() { return nodeId; }
    public static String getNodeName() { return nodeName; }
    public static int getLocalPort() { return localPort; }
    public static boolean isActive() { return active; }

    public static List<String> getLocalIPv4Addresses() {
        List<String> list = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces != null && ifaces.hasMoreElements()) {
                NetworkInterface iface = ifaces.nextElement();
                if (!iface.isUp() || iface.isLoopback()) continue;
                Enumeration<InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        list.add(addr.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) {}
        if (list.isEmpty()) list.add("127.0.0.1");
        return list;
    }

    public static String getPrimaryIp() {
        return getLocalIPv4Addresses().get(0);
    }
}
