package com.p2pchat.model;

import java.time.LocalTime;

/**
 * Model informasi peer yang terhubung langsung (P2P).
 */
public class Peer {
    private final String id;        // Connection ID lokal
    private String nodeId;          // Node ID unik milik peer remote
    private String name;
    private final String ip;
    private int listenPort;
    private String sharedKey;
    private volatile boolean handshakeDone;
    private final LocalTime connectedAt;

    public Peer(String id, String ip) {
        this.id = id;
        this.nodeId = "";
        this.name = "Peer-" + id;
        this.ip = ip;
        this.connectedAt = LocalTime.now();
    }

    public String getId() { return id; }
    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getIp() { return ip; }
    public int getListenPort() { return listenPort; }
    public void setListenPort(int listenPort) { this.listenPort = listenPort; }
    public String getSharedKey() { return sharedKey; }
    public void setSharedKey(String sharedKey) { this.sharedKey = sharedKey; }
    public boolean isHandshakeDone() { return handshakeDone; }
    public void setHandshakeDone(boolean handshakeDone) { this.handshakeDone = handshakeDone; }
    public LocalTime getConnectedAt() { return connectedAt; }
}
