package com.p2pchat.util;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.UUID;

/**
 * Menyimpan informasi sesi node yang sedang aktif (nodeId, nama perangkat, port, IP lokal/host).
 */
public class Session {
    private static String nodeId = generateNodeId();
    private static String nodeName = "";
    private static int localPort = 5000;
    private static String hostIp = "";
    private static boolean active = false;

    private static String generateNodeId() {
        return "node_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    public static void start(String name, int port) {
        start(name, port, getPrimaryIp());
    }

    public static void start(String name, int port, String customHostIp) {
        if (nodeId == null || nodeId.isEmpty()) {
            nodeId = generateNodeId();
        }
        nodeName = name;
        localPort = port;
        hostIp = (customHostIp == null || customHostIp.trim().isEmpty()) ? getPrimaryIp() : customHostIp.trim();
        active = true;
    }

    public static void clear() {
        hostIp = "";
        active = false;
    }

    public static String getNodeId() { return nodeId; }
    public static String getNodeName() { return nodeName; }
    public static int getLocalPort() { return localPort; }
    public static String getHostIp() { return (hostIp == null || hostIp.isEmpty()) ? getPrimaryIp() : hostIp; }
    public static void setHostIp(String ip) { hostIp = ip == null ? "" : ip.trim(); }
    public static boolean isActive() { return active; }

    private static boolean isVirtualOrDeprioritized(NetworkInterface iface) {
        String name = ((iface.getDisplayName() != null ? iface.getDisplayName() : "") + " "
                + (iface.getName() != null ? iface.getName() : "")).toLowerCase();
        return name.contains("virtual")
                || name.contains("vmware")
                || name.contains("vbox")
                || name.contains("wsl")
                || name.contains("hyper-v")
                || name.contains("vethernet")
                || name.contains("loopback")
                || name.contains("tailscale")
                || name.contains("zerotier")
                || name.contains("docker")
                || name.contains("bluetooth");
    }

    public static List<String> getLocalIPv4Addresses() {
        List<String> physical = new ArrayList<>();
        List<String> virtualOrOther = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces != null && ifaces.hasMoreElements()) {
                NetworkInterface iface = ifaces.nextElement();
                if (!iface.isUp() || iface.isLoopback()) continue;
                boolean deprioritized = isVirtualOrDeprioritized(iface);
                Enumeration<InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        if (deprioritized) {
                            virtualOrOther.add(addr.getHostAddress());
                        } else {
                            physical.add(addr.getHostAddress());
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        List<String> list = new ArrayList<>(physical.size() + virtualOrOther.size());
        list.addAll(physical);
        list.addAll(virtualOrOther);
        if (list.isEmpty()) list.add("127.0.0.1");
        return list;
    }

    public static String getPrimaryIp() {
        return getLocalIPv4Addresses().get(0);
    }
}
