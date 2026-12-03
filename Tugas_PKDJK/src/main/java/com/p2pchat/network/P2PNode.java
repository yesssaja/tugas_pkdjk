package com.p2pchat.network;

import com.p2pchat.config.AppConfig;
import com.p2pchat.model.Envelope;
import com.p2pchat.model.Peer;
import com.p2pchat.service.CryptoService;
import com.p2pchat.util.JsonUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Layer transport jaringan True Peer-to-Peer (TCP Socket tanpa server pusat).
 * Mendukung handshake Diffie-Hellman E2EE, kirim teks terenkripsi, gambar terenkripsi,
 * event room, serta sinyal HOST_SHUTDOWN.
 */
public class P2PNode {

    public interface PacketHandler {
        void onNodeStarted(int port);
        void onNodeStopped();
        void onLog(String text, boolean isError);
        void onPeerReady(Peer peer, boolean isPrimaryHost);
        void onPeerDisconnected(Peer peer, boolean isPrimaryHost);
        void onPacket(Peer peer, Map<String, Object> data);
    }

    private static class PeerConnection {
        final Peer peer;
        final Socket socket;
        final BufferedReader reader;
        final PrintWriter writer;
        final boolean isPrimaryHost;

        PeerConnection(Peer peer, Socket socket, boolean isPrimaryHost) throws IOException {
            this.peer = peer;
            this.socket = socket;
            this.isPrimaryHost = isPrimaryHost;
            this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        synchronized void send(Map<String, Object> payload) {
            try {
                writer.println(JsonUtil.stringify(payload));
            } catch (Exception ignored) {}
        }

        void close() {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private final CryptoService crypto;
    private final PacketHandler handler;
    private final Map<String, PeerConnection> connections = new ConcurrentHashMap<>();
    private final AtomicInteger peerSeq = new AtomicInteger(1);

    private volatile boolean running = false;
    private String myNodeId = "";
    private String nodeName = "Peer";
    private int listenPort = 5000;
    private ServerSocket serverSocket;

    public P2PNode(CryptoService crypto, PacketHandler handler) {
        this.crypto = crypto;
        this.handler = handler;
    }

    public boolean isRunning() { return running; }
    public String getMyNodeId() { return myNodeId; }
    public String getNodeName() { return nodeName; }
    public int getListenPort() { return listenPort; }

    public List<Peer> getConnectedPeers() {
        List<Peer> list = new ArrayList<>();
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone()) {
                list.add(pc.peer);
            }
        }
        return list;
    }

    public Peer findPeerByNodeId(String targetNodeId) {
        if (targetNodeId == null || targetNodeId.isEmpty()) return null;
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone() && targetNodeId.equals(pc.peer.getNodeId())) {
                return pc.peer;
            }
        }
        return null;
    }

    public void start(String nodeId, String name, int port) throws IOException {
        start(nodeId, name, "", port);
    }

    public void start(String nodeId, String name, String hostIp, int port) throws IOException {
        if (running) return;
        this.myNodeId = nodeId;
        this.nodeName = name;
        this.listenPort = port;
        crypto.generateKeyPair();

        serverSocket = new ServerSocket(port);
        running = true;

        if (handler != null) {
            handler.onNodeStarted(port);
            String addrLabel = (hostIp != null && !hostIp.trim().isEmpty())
                    ? (hostIp.trim() + ":" + port)
                    : ("port " + port);
            handler.onLog("Node ZYNC aktif di " + addrLabel + " (E2EE Diffie-Hellman siap).", false);
        }

        Thread acceptThread = new Thread(this::acceptLoop, "ZYNC-Accept-" + port);
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public void stop() {
        if (!running) return;
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}

        for (PeerConnection pc : new ArrayList<>(connections.values())) {
            pc.close();
        }
        connections.clear();

        if (handler != null) {
            handler.onLog("Node ZYNC dihentikan.", false);
            handler.onNodeStopped();
        }
    }

    public void connectToPeer(String host, int port, boolean asPrimaryHost) {
        int timeout = AppConfig.getInstance().getConnectTimeoutMs();
        Thread t = new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), timeout);
                attachSocket(s, asPrimaryHost);
            } catch (IOException e) {
                if (handler != null) {
                    handler.onLog("Gagal terhubung ke " + host + ":" + port + " (" + e.getMessage() + ")", true);
                }
            }
        }, "ZYNC-Connect-" + host + ":" + port);
        t.setDaemon(true);
        t.start();
    }

    public void disconnectPeer(String peerId) {
        PeerConnection pc = connections.get(peerId);
        if (pc != null) pc.close();
    }

    public boolean sendToNode(String targetNodeId, Map<String, Object> payload) {
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone() && targetNodeId.equals(pc.peer.getNodeId())) {
                pc.send(payload);
                return true;
            }
        }
        return false;
    }

    public void broadcastRaw(Map<String, Object> payload) {
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone()) {
                pc.send(payload);
            }
        }
    }

    public boolean sendEncryptedChatToNode(String targetNodeId, String roomId, String plainText) {
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone() && targetNodeId.equals(pc.peer.getNodeId())) {
                Envelope env = crypto.encrypt(plainText, pc.peer.getSharedKey());
                pc.send(JsonUtil.obj(
                        "type", "CHAT",
                        "roomId", roomId,
                        "senderId", myNodeId,
                        "sender", nodeName,
                        "ct", env.getCt(),
                        "nonce", env.getNonce(),
                        "mac", env.getMac()
                ));
                return true;
            }
        }
        return false;
    }

    public int sendEncryptedChatToNodes(Iterable<String> targetNodeIds, String roomId, String plainText) {
        int sent = 0;
        for (String tid : targetNodeIds) {
            if (tid != null && !tid.equals(myNodeId)) {
                if (sendEncryptedChatToNode(tid, roomId, plainText)) sent++;
            }
        }
        return sent;
    }

    public boolean sendEncryptedImageToNode(String targetNodeId, String roomId, String base64Img, String fileName) {
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone() && targetNodeId.equals(pc.peer.getNodeId())) {
                Envelope env = crypto.encrypt(base64Img, pc.peer.getSharedKey());
                pc.send(JsonUtil.obj(
                        "type", "IMAGE",
                        "roomId", roomId,
                        "senderId", myNodeId,
                        "sender", nodeName,
                        "fileName", fileName,
                        "ct", env.getCt(),
                        "nonce", env.getNonce(),
                        "mac", env.getMac()
                ));
                return true;
            }
        }
        return false;
    }

    public int sendEncryptedImageToNodes(Iterable<String> targetNodeIds, String roomId, String base64Img, String fileName) {
        int sent = 0;
        for (String tid : targetNodeIds) {
            if (tid != null && !tid.equals(myNodeId)) {
                if (sendEncryptedImageToNode(tid, roomId, base64Img, fileName)) sent++;
            }
        }
        return sent;
    }

    public boolean sendEncryptedFileToNode(String targetNodeId, String roomId, String base64File, String fileName) {
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone() && targetNodeId.equals(pc.peer.getNodeId())) {
                Envelope env = crypto.encrypt(base64File, pc.peer.getSharedKey());
                pc.send(JsonUtil.obj(
                        "type", "FILE",
                        "roomId", roomId,
                        "senderId", myNodeId,
                        "sender", nodeName,
                        "fileName", fileName,
                        "ct", env.getCt(),
                        "nonce", env.getNonce(),
                        "mac", env.getMac()
                ));
                return true;
            }
        }
        return false;
    }

    public int sendEncryptedFileToNodes(Iterable<String> targetNodeIds, String roomId, String base64File, String fileName) {
        int sent = 0;
        for (String tid : targetNodeIds) {
            if (tid != null && !tid.equals(myNodeId)) {
                if (sendEncryptedFileToNode(tid, roomId, base64File, fileName)) sent++;
            }
        }
        return sent;
    }

    public boolean sendEncryptedVoiceToNode(String targetNodeId, String roomId, String base64Pcm) {
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone() && targetNodeId.equals(pc.peer.getNodeId())) {
                Envelope env = crypto.encrypt(base64Pcm, pc.peer.getSharedKey());
                pc.send(JsonUtil.obj(
                        "type", "VOICE",
                        "roomId", roomId,
                        "senderId", myNodeId,
                        "sender", nodeName,
                        "ct", env.getCt(),
                        "nonce", env.getNonce(),
                        "mac", env.getMac()
                ));
                return true;
            }
        }
        return false;
    }

    public void sendEncryptedVoiceToNodes(Iterable<String> targetNodeIds, String roomId, String base64Pcm) {
        for (String tid : targetNodeIds) {
            if (tid != null && !tid.equals(myNodeId)) {
                sendEncryptedVoiceToNode(tid, roomId, base64Pcm);
            }
        }
    }

    public boolean sendEncryptedVideoToNode(String targetNodeId, String roomId, String base64Jpeg) {
        for (PeerConnection pc : connections.values()) {
            if (pc.peer.isHandshakeDone() && targetNodeId.equals(pc.peer.getNodeId())) {
                Envelope env = crypto.encrypt(base64Jpeg, pc.peer.getSharedKey());
                pc.send(JsonUtil.obj(
                        "type", "VIDEO_FRAME",
                        "roomId", roomId,
                        "senderId", myNodeId,
                        "sender", nodeName,
                        "ct", env.getCt(),
                        "nonce", env.getNonce(),
                        "mac", env.getMac()
                ));
                return true;
            }
        }
        return false;
    }

    public void sendEncryptedVideoToNodes(Iterable<String> targetNodeIds, String roomId, String base64Jpeg) {
        for (String tid : targetNodeIds) {
            if (tid != null && !tid.equals(myNodeId)) {
                sendEncryptedVideoToNode(tid, roomId, base64Jpeg);
            }
        }
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                attachSocket(socket, false);
            } catch (IOException e) {
                if (running && handler != null) {
                    handler.onLog("Listener error: " + e.getMessage(), true);
                }
            }
        }
    }

    private void attachSocket(Socket socket, boolean isPrimaryHost) {
        try {
            String id = String.valueOf(peerSeq.getAndIncrement());
            String ip = socket.getInetAddress().getHostAddress();
            Peer peer = new Peer(id, ip);
            PeerConnection pc = new PeerConnection(peer, socket, isPrimaryHost);
            connections.put(id, pc);

            pc.send(JsonUtil.obj(
                    "type", "HELLO",
                    "nodeId", myNodeId,
                    "name", nodeName,
                    "listenPort", listenPort,
                    "pubKey", crypto.getPublicKeyHex()
            ));

            Thread readerThread = new Thread(() -> readLoop(pc), "ZYNC-Peer-" + id);
            readerThread.setDaemon(true);
            readerThread.start();
        } catch (IOException e) {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private void readLoop(PeerConnection pc) {
        Peer peer = pc.peer;
        try {
            String line;
            while (running && (line = pc.reader.readLine()) != null) {
                Map<String, Object> data = JsonUtil.parseObject(line);
                if (data == null) continue;
                String type = JsonUtil.str(data, "type");

                if ("HELLO".equals(type)) {
                    String remoteNodeId = JsonUtil.str(data, "nodeId");
                    String remoteName = JsonUtil.str(data, "name").trim();
                    if (!remoteNodeId.isEmpty()) peer.setNodeId(remoteNodeId);
                    if (!remoteName.isEmpty()) peer.setName(remoteName);
                    peer.setListenPort(JsonUtil.integer(data, "listenPort", pc.socket.getPort()));

                    String sharedKey = crypto.computeSharedKey(JsonUtil.str(data, "pubKey"));
                    peer.setSharedKey(sharedKey);
                    peer.setHandshakeDone(!sharedKey.isEmpty());

                    if (handler != null) {
                        handler.onPeerReady(peer, pc.isPrimaryHost);
                    }
                } else {
                    if (handler != null) {
                        handler.onPacket(peer, data);
                    }
                }
            }
        } catch (IOException ignored) {
        } finally {
            connections.remove(peer.getId());
            pc.close();
            if (running && handler != null) {
                handler.onPeerDisconnected(peer, pc.isPrimaryHost);
            }
        }
    }
}
