package p2p;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * True Peer-to-Peer (P2P) Node murni tanpa server pusat.
 * Setiap node bertindak sekaligus sebagai listener (ServerSocket) dan inisiator (Socket)
 * dengan handshake Diffie-Hellman E2EE langsung antar peer.
 */
public class P2PNode {

    public static class PeerInfo {
        public final String id;
        public String name;
        public final String ip;
        public int listenPort;
        public String sharedKey;
        public volatile boolean handshakeDone = false;

        final Socket socket;
        final BufferedReader reader;
        final PrintWriter writer;

        PeerInfo(String id, Socket socket, String ip) throws IOException {
            this.id = id;
            this.name = "Peer-" + id;
            this.ip = ip;
            this.socket = socket;
            this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        synchronized void send(Map<String, Object> payload) {
            try {
                writer.println(JsonUtil.stringify(payload));
            } catch (Exception ignored) {}
        }

        void close() {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    public interface P2PListener {
        void onNodeStarted(int port);
        void onNodeStopped();
        void onSystemMessage(String text, boolean isError);
        void onPeersUpdated(List<PeerInfo> peers);
        void onChatReceived(PeerInfo peer, String senderName, String text, boolean encrypted);
    }

    private final P2PListener listener;
    private final CryptoUtil crypto = new CryptoUtil();
    private final Map<String, PeerInfo> peers = new ConcurrentHashMap<>();
    private final AtomicInteger peerSeq = new AtomicInteger(1);

    private volatile boolean running = false;
    private String nodeName = "Peer";
    private int listenPort = 5000;
    private ServerSocket serverSocket;

    public P2PNode(P2PListener listener) {
        this.listener = listener;
    }

    public boolean isRunning() {
        return running;
    }

    public String getNodeName() {
        return nodeName;
    }

    public int getListenPort() {
        return listenPort;
    }

    public int getReadyPeerCount() {
        int count = 0;
        for (PeerInfo p : peers.values()) {
            if (p.handshakeDone) count++;
        }
        return count;
    }

    public void start(String name, int port) throws IOException {
        if (running) return;
        this.nodeName = (name == null || name.trim().isEmpty()) ? "Peer" : name.trim();
        this.listenPort = port;
        crypto.generateDHKeys();

        serverSocket = new ServerSocket(port);
        running = true;

        if (listener != null) {
            listener.onNodeStarted(port);
            listener.onSystemMessage("Node P2P aktif di port " + port + " (E2EE Diffie-Hellman siap).", false);
        }

        Thread acceptThread = new Thread(this::acceptLoop, "P2P-Accept-" + port);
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

        for (PeerInfo p : new ArrayList<>(peers.values())) {
            p.close();
        }
        peers.clear();

        if (listener != null) {
            listener.onPeersUpdated(new ArrayList<>());
            listener.onSystemMessage("Node P2P dihentikan. Semua jalur langsung ditutup.", false);
            listener.onNodeStopped();
        }
    }

    public void connectToPeer(String host, int port) {
        if (!running) {
            if (listener != null) {
                listener.onSystemMessage("Aktifkan Node P2P terlebih dahulu sebelum menghubungkan peer.", true);
            }
            return;
        }
        String targetHost = (host == null || host.trim().isEmpty()) ? "127.0.0.1" : host.trim();

        Thread t = new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(targetHost, port), 4000);
                attachSocket(s);
            } catch (IOException e) {
                if (listener != null) {
                    listener.onSystemMessage("Gagal terhubung ke " + targetHost + ":" + port + " (" + e.getMessage() + ")", true);
                }
            }
        }, "P2P-Connect-" + targetHost + ":" + port);
        t.setDaemon(true);
        t.start();
    }

    public void disconnectPeer(String peerId) {
        PeerInfo p = peers.get(peerId);
        if (p != null) {
            p.close();
        }
    }

    public int sendChat(String plainText) {
        if (!running || plainText == null || plainText.isEmpty()) return 0;
        int sent = 0;
        for (PeerInfo p : peers.values()) {
            if (p.handshakeDone && p.sharedKey != null && !p.sharedKey.isEmpty()) {
                CryptoUtil.Envelope env = CryptoUtil.encryptText(plainText, p.sharedKey);
                p.send(JsonUtil.obj(
                        "type", "CHAT",
                        "sender", nodeName,
                        "ct", env.ct,
                        "nonce", env.nonce,
                        "mac", env.mac
                ));
                sent++;
            }
        }
        return sent;
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                attachSocket(socket);
            } catch (IOException e) {
                if (running && listener != null) {
                    listener.onSystemMessage("Listener error: " + e.getMessage(), true);
                }
            }
        }
    }

    private void attachSocket(Socket socket) {
        try {
            String peerId = String.valueOf(peerSeq.getAndIncrement());
            String ip = socket.getInetAddress().getHostAddress();
            PeerInfo peer = new PeerInfo(peerId, socket, ip);
            peers.put(peerId, peer);

            // Kirim HELLO + Public Key DH untuk membentuk jalur E2EE langsung
            peer.send(JsonUtil.obj(
                    "type", "HELLO",
                    "name", nodeName,
                    "listenPort", listenPort,
                    "pubKey", crypto.getPublicKeyHex()
            ));

            Thread readerThread = new Thread(() -> readLoop(peer), "P2P-Peer-" + peerId);
            readerThread.setDaemon(true);
            readerThread.start();
        } catch (IOException e) {
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private void readLoop(PeerInfo peer) {
        try {
            String line;
            while (running && (line = peer.reader.readLine()) != null) {
                Map<String, Object> data = JsonUtil.parseObject(line);
                if (data == null) continue;
                String type = JsonUtil.str(data, "type");

                if ("HELLO".equals(type)) {
                    String name = JsonUtil.str(data, "name").trim();
                    if (!name.isEmpty()) peer.name = name;
                    peer.listenPort = JsonUtil.integer(data, "listenPort", peer.socket.getPort());
                    String pubKey = JsonUtil.str(data, "pubKey");
                    peer.sharedKey = crypto.computeSharedKey(pubKey);
                    peer.handshakeDone = !peer.sharedKey.isEmpty();

                    if (listener != null) {
                        listener.onSystemMessage("Jalur P2P langsung terbentuk dengan " + peer.name
                                + " (" + peer.ip + ":" + peer.listenPort + ") • E2EE Aktif.", false);
                        listener.onPeersUpdated(getReadyPeers());
                    }
                } else if ("CHAT".equals(type)) {
                    String sender = JsonUtil.str(data, "sender");
                    if (sender.isEmpty()) sender = peer.name;
                    String ct = JsonUtil.str(data, "ct");
                    String nonce = JsonUtil.str(data, "nonce");
                    String mac = JsonUtil.str(data, "mac");
                    String plain = CryptoUtil.decryptText(ct, nonce, mac, peer.sharedKey);
                    if (listener != null) {
                        if (plain != null) {
                            listener.onChatReceived(peer, sender, plain, true);
                        } else {
                            listener.onChatReceived(peer, sender, "[!] Gagal dekripsi / MAC tidak valid", false);
                        }
                    }
                }
            }
        } catch (IOException ignored) {
        } finally {
            peers.remove(peer.id);
            peer.close();
            if (running && listener != null) {
                if (peer.handshakeDone) {
                    listener.onSystemMessage("Jalur P2P dengan " + peer.name + " terputus.", false);
                }
                listener.onPeersUpdated(getReadyPeers());
            }
        }
    }

    private List<PeerInfo> getReadyPeers() {
        List<PeerInfo> list = new ArrayList<>();
        for (PeerInfo p : peers.values()) {
            if (p.handshakeDone) list.add(p);
        }
        return list;
    }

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
}
