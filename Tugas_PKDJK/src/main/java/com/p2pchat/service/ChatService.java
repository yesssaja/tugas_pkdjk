package com.p2pchat.service;

import com.p2pchat.model.GroupRoom;
import com.p2pchat.model.Message;
import com.p2pchat.model.NotificationItem;
import com.p2pchat.model.Peer;
import com.p2pchat.network.P2PListener;
import com.p2pchat.network.P2PNode;
import com.p2pchat.util.JsonUtil;
import com.p2pchat.util.Session;
import com.p2pchat.util.TimeFormatter;
import com.p2pchat.util.Validator;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Layanan logika bisnis utama ZYNC:
 * - Manajemen Node P2P (Host & Client; jika Host keluar, Client ikut keluar otomatis)
 * - Room Chat Pribadi & Grup Chat ber-kode Admin + Hapus Grup
 * - Pertanda masuk/keluar room chat & peer terputus
 * - Kirim teks & gambar terenkripsi E2EE
 * - Notifikasi real-time
 */
public class ChatService implements P2PNode.PacketHandler {

    private static final String CODE_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_IMAGE_WIDTH = 340;

    private final CryptoService cryptoService;
    private final VoiceChatService voiceChatService = new VoiceChatService();
    private final P2PNode node;
    private final P2PListener viewListener;

    private final Map<String, GroupRoom> groups = new LinkedHashMap<>();
    private final Map<String, NotificationItem> notifications = new LinkedHashMap<>();
    private final Map<String, List<Message>> roomHistories = new ConcurrentHashMap<>();

    private boolean isHostMode = false;
    private String primaryHostNodeId = null;
    private String currentRoomId = null;
    private String currentPrivateTargetNodeId = null;

    public ChatService(P2PListener viewListener) {
        this.viewListener = viewListener;
        this.cryptoService = new CryptoService();
        this.node = new P2PNode(cryptoService, this);
    }

    public boolean isRunning() { return node.isRunning(); }
    public boolean isHostMode() { return isHostMode; }
    public boolean isVoiceActive() { return voiceChatService.isCapturing(); }
    public int getListenPort() { return node.getListenPort(); }
    public String getCurrentRoomId() { return currentRoomId; }
    public List<Peer> getConnectedPeers() { return node.getConnectedPeers(); }
    public List<GroupRoom> getGroups() { return new ArrayList<>(groups.values()); }
    public List<NotificationItem> getNotifications() { return new ArrayList<>(notifications.values()); }

    // ==================== KONTROL NODE & PEER ====================

    public String startNode(String rawName, String rawPort, boolean asHost) throws IllegalArgumentException, IOException {
        return startNode(rawName, null, rawPort, asHost);
    }

    public String startNode(String rawName, String rawHostIp, String rawPort, boolean asHost) throws IllegalArgumentException, IOException {
        String name = Validator.isBlank(rawName)
                ? "Peer-" + (new Random().nextInt(90) + 10)
                : rawName.trim();

        int port = Validator.parsePort(rawPort);
        if (!Validator.isValidListenPort(port)) {
            throw new IllegalArgumentException("Port lokal harus berupa angka antara 1024 - 65535.");
        }

        String effectiveIp = Session.getPrimaryIp();
        if (asHost && !Validator.isBlank(rawHostIp)) {
            String candidate = rawHostIp.trim();
            if (!isValidHostOrIp(candidate)) {
                throw new IllegalArgumentException("Alamat IP Host tidak valid. Contoh: 192.168.1.10");
            }
            effectiveIp = candidate;
        }

        this.isHostMode = asHost;
        this.primaryHostNodeId = null;
        Session.start(name, port, effectiveIp);
        node.start(Session.getNodeId(), name, effectiveIp, port);
        return name;
    }

    private static boolean isValidHostOrIp(String host) {
        if (host == null || host.isEmpty() || host.matches(".*\\s+.*")) {
            return false;
        }
        if (host.matches("^[0-9.]+$")) {
            String[] parts = host.split("\\.", -1);
            if (parts.length != 4) return false;
            for (String p : parts) {
                if (p.isEmpty() || p.length() > 3) return false;
                try {
                    int val = Integer.parseInt(p);
                    if (val < 0 || val > 255) return false;
                } catch (NumberFormatException e) {
                    return false;
                }
            }
            return true;
        }
        try {
            InetAddress.getByName(host);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void stopNode() {
        voiceChatService.stopAll();
        if (node.isRunning()) {
            // Jika sedang di room, beri tahu peer lain bahwa kita keluar room
            if (currentRoomId != null) {
                sendRoomEvent(currentRoomId, "LEAVE");
            }
            // Jika Host keluar, beritahu semua Client yang terhubung agar otomatis keluar juga!
            if (isHostMode) {
                node.broadcastRaw(JsonUtil.obj(
                        "type", "HOST_SHUTDOWN",
                        "hostId", Session.getNodeId(),
                        "hostName", Session.getNodeName()
                ));
                try { Thread.sleep(80); } catch (InterruptedException ignored) {}
            }
        }
        node.stop();
        Session.clear();
        isHostMode = false;
        primaryHostNodeId = null;
        currentRoomId = null;
        currentPrivateTargetNodeId = null;
        groups.clear();
        notifications.clear();
        roomHistories.clear();
        fireGroupsUpdated();
        fireNotificationsUpdated(null);
    }

    public void connectPeer(String rawHost, String rawPort, boolean asPrimaryHost) {
        if (!node.isRunning()) {
            fireLog("Aktifkan Node ZYNC terlebih dahulu sebelum menghubungkan peer.", true);
            return;
        }
        String host = rawHost == null ? "" : rawHost.trim();
        int port = Validator.parsePort(rawPort);
        if (Validator.isBlank(host) || port < 1) {
            fireLog("Masukkan IP dan Port peer yang valid.", true);
            return;
        }
        if (Validator.isSelfTarget(host, port, node.getListenPort())) {
            fireLog("Tidak dapat terhubung ke port milik sendiri (" + port + ").", true);
            return;
        }
        fireLog("Menghubungkan jalur P2P langsung ke " + host + ":" + port + "...", false);
        node.connectToPeer(host, port, asPrimaryHost);
    }

    public void disconnectPeer(String peerId) {
        node.disconnectPeer(peerId);
    }

    // ==================== ROOM CHAT PRIBADI ====================

    public void openPrivateChat(String targetNodeId, String draftText) {
        if (!node.isRunning() || Validator.isBlank(targetNodeId)) return;
        Peer peer = node.findPeerByNodeId(targetNodeId);
        if (peer == null) {
            fireLog("Peer tujuan sedang tidak terhubung.", true);
            return;
        }

        if (currentRoomId != null) {
            sendRoomEvent(currentRoomId, "LEAVE");
        }

        String roomId = makePrivateRoomId(Session.getNodeId(), targetNodeId);
        currentRoomId = roomId;
        currentPrivateTargetNodeId = targetNodeId;

        clearNotificationsForRoom(roomId);

        node.sendToNode(targetNodeId, JsonUtil.obj(
                "type", "CHAT_INVITE",
                "fromId", Session.getNodeId(),
                "fromName", Session.getNodeName(),
                "roomId", roomId
        ));
        sendRoomEvent(roomId, "ENTER");

        List<Message> history = getOrCreateHistory(roomId);
        if (viewListener != null) {
            viewListener.onRoomOpened(
                    roomId,
                    "Chat: " + peer.getName(),
                    "Chat Pribadi (" + peer.getIp() + ") • E2EE Aktif",
                    false,
                    false,
                    "",
                    "",
                    new ArrayList<>(history),
                    draftText == null ? "" : draftText
            );
        }
    }

    // ==================== GRUP CHAT ====================

    public void createGroup(String rawGroupName) {
        if (!node.isRunning()) {
            fireLog("Aktifkan Node ZYNC terlebih dahulu.", true);
            return;
        }
        String name = rawGroupName == null ? "" : rawGroupName.trim();
        if (name.isEmpty()) {
            fireLog("Nama grup tidak boleh kosong.", true);
            return;
        }
        if (name.length() > 40) name = name.substring(0, 40);

        String groupId = "grp:" + randomHex(4);
        String joinCode = generateJoinCode(6);

        GroupRoom group = new GroupRoom(
                groupId, name, Session.getNodeId(), Session.getNodeName(), joinCode, true
        );
        groups.put(groupId, group);

        broadcastGroupAnnounce(group);
        fireGroupsUpdated();

        appendHistory(groupId, Message.system(
                "Grup '" + name + "' dibuat. Kode join (khusus Admin): " + joinCode,
                TimeFormatter.nowChat(), false));
        openGroupRoomInternal(group);
    }

    public void enterOrJoinGroup(String groupId, String inputCode) {
        GroupRoom group = groups.get(groupId);
        if (group == null) {
            fireLog("Grup tidak ditemukan.", true);
            return;
        }

        if (group.isAdmin(Session.getNodeId()) || group.isJoined()) {
            openGroupRoomInternal(group);
            return;
        }

        String code = inputCode == null ? "" : inputCode.trim().toUpperCase();
        if (code.isEmpty()) {
            fireLog("Masukkan kode join dari admin grup.", true);
            return;
        }

        boolean sent = node.sendToNode(group.getAdminId(), JsonUtil.obj(
                "type", "GROUP_JOIN_REQ",
                "groupId", groupId,
                "joinCode", code,
                "fromId", Session.getNodeId(),
                "fromName", Session.getNodeName()
        ));
        if (!sent) {
            fireLog("Admin grup (" + group.getAdminName() + ") sedang tidak terhubung.", true);
        }
    }

    public void requestGroupCodeFromAdmin(String groupId) {
        GroupRoom group = groups.get(groupId);
        if (group == null) {
            fireLog("Grup tidak ditemukan.", true);
            return;
        }
        boolean sent = node.sendToNode(group.getAdminId(), JsonUtil.obj(
                "type", "CODE_REQUEST",
                "groupId", group.getId(),
                "groupName", group.getName(),
                "fromId", Session.getNodeId(),
                "fromName", Session.getNodeName()
        ));
        if (!sent) {
            fireLog("Admin grup (" + group.getAdminName() + ") sedang offline.", true);
            return;
        }
        String draft = "Halo Admin, boleh minta kode join untuk grup \"" + group.getName() + "\"?";
        openPrivateChat(group.getAdminId(), draft);
    }

    public void deleteGroup(String groupId) {
        GroupRoom group = groups.get(groupId);
        if (group == null) return;
        if (!group.isAdmin(Session.getNodeId())) {
            fireLog("Hanya admin grup yang dapat menghapus grup.", true);
            return;
        }

        groups.remove(groupId);
        roomHistories.remove(groupId);
        clearNotificationsForRoom(groupId);
        if (groupId.equals(currentRoomId)) {
            currentRoomId = null;
        }

        node.broadcastRaw(JsonUtil.obj(
                "type", "GROUP_DELETE",
                "groupId", groupId,
                "groupName", group.getName(),
                "adminId", Session.getNodeId()
        ));

        fireGroupsUpdated();
        if (viewListener != null) {
            viewListener.onGroupDeleted(groupId, group.getName());
        }
    }

    public void leaveCurrentRoom() {
        if (voiceChatService.isCapturing() && currentRoomId != null) {
            sendRoomEvent(currentRoomId, "VOICE_OFF");
        }
        voiceChatService.stopAll();
        if (currentRoomId != null) {
            if (node.isRunning()) {
                sendRoomEvent(currentRoomId, "LEAVE");
            }
            // Hapus riwayat room saat keluar agar ketika masuk lagi room sudah clear
            roomHistories.remove(currentRoomId);
        }
        currentRoomId = null;
        currentPrivateTargetNodeId = null;
    }

    public boolean toggleVoiceChat() {
        if (!node.isRunning() || currentRoomId == null) return false;
        String roomId = currentRoomId;

        if (voiceChatService.isCapturing()) {
            voiceChatService.stopCapture();
            sendRoomEvent(roomId, "VOICE_OFF");
            Message sys = Message.system("Anda mematikan Voice Chat (VChat).", TimeFormatter.nowChat(), false);
            appendHistory(roomId, sys);
            fireRoomMessage(roomId, sys);
            return false;
        }

        voiceChatService.startCapture(
                chunkB64 -> sendVoiceChunkInRoom(roomId, chunkB64),
                errMsg -> {
                    Message err = Message.system(errMsg, TimeFormatter.nowChat(), true);
                    appendHistory(roomId, err);
                    fireRoomMessage(roomId, err);
                }
        );

        if (voiceChatService.isCapturing()) {
            sendRoomEvent(roomId, "VOICE_ON");
            Message sys = Message.system("Voice Chat (VChat) aktif — mikrofon Anda menyala (E2EE).", TimeFormatter.nowChat(), false);
            appendHistory(roomId, sys);
            fireRoomMessage(roomId, sys);
            return true;
        }
        return false;
    }

    private void sendVoiceChunkInRoom(String roomId, String base64Pcm) {
        if (!node.isRunning() || !roomId.equals(currentRoomId)) return;
        if (roomId.startsWith("pm:") && currentPrivateTargetNodeId != null) {
            node.sendEncryptedVoiceToNode(currentPrivateTargetNodeId, roomId, base64Pcm);
        } else if (roomId.startsWith("grp:")) {
            GroupRoom g = groups.get(roomId);
            if (g != null) {
                node.sendEncryptedVoiceToNodes(g.getMemberIds(), roomId, base64Pcm);
            }
        }
    }

    public void clearCurrentRoomHistory() {
        if (currentRoomId != null) {
            roomHistories.remove(currentRoomId);
        }
    }

    // ==================== KIRIM PESAN TEKS & GAMBAR ====================

    public boolean sendMessageInCurrentRoom(String rawText) {
        if (!node.isRunning() || currentRoomId == null || Validator.isBlank(rawText)) return false;
        String text = rawText.trim();

        if (currentRoomId.startsWith("pm:") && currentPrivateTargetNodeId != null) {
            boolean sent = node.sendEncryptedChatToNode(currentPrivateTargetNodeId, currentRoomId, text);
            if (!sent) {
                Message err = Message.system("Peer tujuan sedang offline, pesan gagal dikirim.", TimeFormatter.nowChat(), true);
                appendHistory(currentRoomId, err);
                fireRoomMessage(currentRoomId, err);
                return false;
            }
            Message selfMsg = Message.chat(Session.getNodeName() + " (Anda)", "P2P Direct", text, TimeFormatter.nowChat(), true, true);
            appendHistory(currentRoomId, selfMsg);
            fireRoomMessage(currentRoomId, selfMsg);
            return true;
        }

        if (currentRoomId.startsWith("grp:")) {
            GroupRoom group = groups.get(currentRoomId);
            if (group == null) return false;
            int sent = node.sendEncryptedChatToNodes(group.getMemberIds(), currentRoomId, text);
            Message selfMsg = Message.chat(Session.getNodeName() + " (Anda)", "Grup E2EE", text, TimeFormatter.nowChat(), true, true);
            appendHistory(currentRoomId, selfMsg);
            fireRoomMessage(currentRoomId, selfMsg);
            if (sent == 0) {
                Message info = Message.system("Belum ada anggota grup lain yang online saat ini.", TimeFormatter.nowChat(), false);
                appendHistory(currentRoomId, info);
                fireRoomMessage(currentRoomId, info);
            }
            return true;
        }
        return false;
    }

    public boolean sendImageInCurrentRoom(File imageFile) {
        if (!node.isRunning() || currentRoomId == null || imageFile == null || !imageFile.exists()) return false;
        try {
            BufferedImage original = ImageIO.read(imageFile);
            if (original == null) {
                fireLog("File bukan gambar yang valid.", true);
                return false;
            }
            return sendCapturedPhotoInCurrentRoom(original, imageFile.getName());
        } catch (IOException ex) {
            fireLog("Gagal memproses gambar: " + ex.getMessage(), true);
        }
        return false;
    }

    public boolean sendCapturedPhotoInCurrentRoom(BufferedImage original, String fileName) {
        if (!node.isRunning() || currentRoomId == null || original == null) return false;
        try {
            BufferedImage scaled = scaleImageIfNeeded(original, MAX_IMAGE_WIDTH);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(scaled, "png", baos);
            byte[] imgBytes = baos.toByteArray();
            String base64 = Base64.getEncoder().encodeToString(imgBytes);
            String safeName = (fileName == null || fileName.isEmpty()) ? "foto_zync.png" : fileName;

            if (currentRoomId.startsWith("pm:") && currentPrivateTargetNodeId != null) {
                boolean sent = node.sendEncryptedImageToNode(currentPrivateTargetNodeId, currentRoomId, base64, safeName);
                if (!sent) {
                    Message err = Message.system("Peer tujuan offline, foto gagal dikirim.", TimeFormatter.nowChat(), true);
                    appendHistory(currentRoomId, err);
                    fireRoomMessage(currentRoomId, err);
                    return false;
                }
                Message selfMsg = Message.image(Session.getNodeName() + " (Anda)", "P2P Direct", "", imgBytes, safeName, TimeFormatter.nowChat(), true, true);
                appendHistory(currentRoomId, selfMsg);
                fireRoomMessage(currentRoomId, selfMsg);
                return true;
            }

            if (currentRoomId.startsWith("grp:")) {
                GroupRoom group = groups.get(currentRoomId);
                if (group == null) return false;
                node.sendEncryptedImageToNodes(group.getMemberIds(), currentRoomId, base64, safeName);
                Message selfMsg = Message.image(Session.getNodeName() + " (Anda)", "Grup E2EE", "", imgBytes, safeName, TimeFormatter.nowChat(), true, true);
                appendHistory(currentRoomId, selfMsg);
                fireRoomMessage(currentRoomId, selfMsg);
                return true;
            }
        } catch (IOException ex) {
            fireLog("Gagal memproses foto: " + ex.getMessage(), true);
        }
        return false;
    }

    // ==================== TELFON (VOICE CALL) & VIDEO CALL (VC) ====================

    public boolean startCallInvite(boolean isVideo) {
        if (!node.isRunning() || currentRoomId == null) return false;
        Map<String, Object> payload = JsonUtil.obj(
                "type", "CALL_INVITE",
                "roomId", currentRoomId,
                "fromId", Session.getNodeId(),
                "fromName", Session.getNodeName(),
                "callType", isVideo ? "VIDEO" : "VOICE"
        );
        sendToCurrentRoomPeers(payload);
        Message sys = Message.system("Memanggil " + (isVideo ? "Video Call (VC)" : "Telfon (Voice Call)") + "...", TimeFormatter.nowChat(), false);
        appendHistory(currentRoomId, sys);
        fireRoomMessage(currentRoomId, sys);
        return true;
    }

    public void acceptIncomingCall(String roomId, String callerId, boolean isVideo) {
        if (!node.isRunning()) return;
        node.sendToNode(callerId, JsonUtil.obj(
                "type", "CALL_ACCEPT",
                "roomId", roomId,
                "fromId", Session.getNodeId(),
                "fromName", Session.getNodeName(),
                "callType", isVideo ? "VIDEO" : "VOICE"
        ));
        startCallMedia(roomId);
    }

    public void rejectIncomingCall(String roomId, String callerId) {
        if (!node.isRunning()) return;
        node.sendToNode(callerId, JsonUtil.obj(
                "type", "CALL_REJECT",
                "roomId", roomId,
                "fromId", Session.getNodeId(),
                "fromName", Session.getNodeName()
        ));
    }

    public void endActiveCall(String roomId) {
        voiceChatService.stopAll();
        if (node.isRunning() && roomId != null) {
            Map<String, Object> payload = JsonUtil.obj(
                    "type", "CALL_END",
                    "roomId", roomId,
                    "fromId", Session.getNodeId(),
                    "fromName", Session.getNodeName()
            );
            sendToRoomPeers(roomId, payload);
            Message sys = Message.system("Panggilan berakhir.", TimeFormatter.nowChat(), false);
            appendHistory(roomId, sys);
            if (roomId.equals(currentRoomId)) fireRoomMessage(roomId, sys);
        }
    }

    public void startCallMedia(String roomId) {
        if (!node.isRunning() || roomId == null) return;
        voiceChatService.startCapture(
                chunkB64 -> sendVoiceChunkInRoom(roomId, chunkB64),
                errMsg -> {
                    Message err = Message.system(errMsg, TimeFormatter.nowChat(), true);
                    appendHistory(roomId, err);
                    if (roomId.equals(currentRoomId)) fireRoomMessage(roomId, err);
                }
        );
    }

    public void setCallMicMuted(boolean muted, String roomId) {
        if (muted) {
            voiceChatService.stopCapture();
        } else {
            startCallMedia(roomId);
        }
    }

    public void sendVideoFrameInRoom(String roomId, String base64Jpeg) {
        if (!node.isRunning() || roomId == null || base64Jpeg == null || base64Jpeg.isEmpty()) return;
        if (roomId.startsWith("pm:") && currentPrivateTargetNodeId != null) {
            node.sendEncryptedVideoToNode(currentPrivateTargetNodeId, roomId, base64Jpeg);
        } else if (roomId.startsWith("pm:")) {
            // Cari peer id dari roomId pm:idA:idB
            String target = extractOtherNodeId(roomId, Session.getNodeId());
            if (!target.isEmpty()) node.sendEncryptedVideoToNode(target, roomId, base64Jpeg);
        } else if (roomId.startsWith("grp:")) {
            GroupRoom g = groups.get(roomId);
            if (g != null) node.sendEncryptedVideoToNodes(g.getMemberIds(), roomId, base64Jpeg);
        }
    }

    private void sendToCurrentRoomPeers(Map<String, Object> payload) {
        if (currentRoomId != null) sendToRoomPeers(currentRoomId, payload);
    }

    private void sendToRoomPeers(String roomId, Map<String, Object> payload) {
        if (roomId.startsWith("pm:")) {
            String target = currentPrivateTargetNodeId != null ? currentPrivateTargetNodeId : extractOtherNodeId(roomId, Session.getNodeId());
            if (!target.isEmpty()) node.sendToNode(target, payload);
        } else if (roomId.startsWith("grp:")) {
            GroupRoom g = groups.get(roomId);
            if (g != null) {
                for (String mid : g.getMemberIds()) {
                    if (!mid.equals(Session.getNodeId())) node.sendToNode(mid, payload);
                }
            }
        }
    }

    private static String extractOtherNodeId(String pmRoomId, String myId) {
        String[] parts = pmRoomId.split(":");
        if (parts.length == 3) {
            return parts[1].equals(myId) ? parts[2] : parts[1];
        }
        return "";
    }

    public boolean sendFileInCurrentRoom(File file) {
        if (!node.isRunning() || currentRoomId == null || file == null || !file.exists()) return false;
        long maxBytes = 5L * 1024L * 1024L; // Batas 5 MB agar pengiriman TCP tetap ringan
        if (file.length() > maxBytes) {
            Message err = Message.system("Ukuran file maksimal 5 MB.", TimeFormatter.nowChat(), true);
            appendHistory(currentRoomId, err);
            fireRoomMessage(currentRoomId, err);
            return false;
        }
        try {
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            String base64 = Base64.getEncoder().encodeToString(fileBytes);
            String fileName = file.getName();

            if (currentRoomId.startsWith("pm:") && currentPrivateTargetNodeId != null) {
                boolean sent = node.sendEncryptedFileToNode(currentPrivateTargetNodeId, currentRoomId, base64, fileName);
                if (!sent) {
                    Message err = Message.system("Peer tujuan offline, file gagal dikirim.", TimeFormatter.nowChat(), true);
                    appendHistory(currentRoomId, err);
                    fireRoomMessage(currentRoomId, err);
                    return false;
                }
                Message selfMsg = Message.file(Session.getNodeName() + " (Anda)", "P2P Direct", fileBytes, fileName, TimeFormatter.nowChat(), true, true);
                appendHistory(currentRoomId, selfMsg);
                fireRoomMessage(currentRoomId, selfMsg);
                return true;
            }

            if (currentRoomId.startsWith("grp:")) {
                GroupRoom group = groups.get(currentRoomId);
                if (group == null) return false;
                node.sendEncryptedFileToNodes(group.getMemberIds(), currentRoomId, base64, fileName);
                Message selfMsg = Message.file(Session.getNodeName() + " (Anda)", "Grup E2EE", fileBytes, fileName, TimeFormatter.nowChat(), true, true);
                appendHistory(currentRoomId, selfMsg);
                fireRoomMessage(currentRoomId, selfMsg);
                return true;
            }
        } catch (IOException ex) {
            fireLog("Gagal membaca file: " + ex.getMessage(), true);
        }
        return false;
    }

    public void dismissNotification(String key) {
        if (notifications.remove(key) != null) {
            fireNotificationsUpdated(null);
        }
    }

    // ==================== CALLBACK DARI P2PNode ====================

    @Override
    public void onNodeStarted(int port) {
        if (viewListener != null) viewListener.onNodeStarted(port);
    }

    @Override
    public void onNodeStopped() {
        if (viewListener != null) viewListener.onNodeStopped();
    }

    @Override
    public void onLog(String text, boolean isError) {
        fireLog(text, isError);
    }

    @Override
    public void onPeerReady(Peer peer, boolean isPrimaryHost) {
        if (isPrimaryHost && !isHostMode) {
            primaryHostNodeId = peer.getNodeId();
        }
        fireLog("Jalur P2P terbentuk dengan " + peer.getName() + " (" + peer.getIp() + ":" + peer.getListenPort() + ") • E2EE Aktif.", false);
        if (viewListener != null) viewListener.onPeersUpdated(node.getConnectedPeers());

        for (GroupRoom g : groups.values()) {
            if (g.isAdmin(Session.getNodeId())) {
                sendGroupAnnounceTo(peer.getNodeId(), g);
            }
        }
    }

    @Override
    public void onPeerDisconnected(Peer peer, boolean isPrimaryHost) {
        boolean hostLost = !isHostMode && (isPrimaryHost
                || (primaryHostNodeId != null && primaryHostNodeId.equals(peer.getNodeId())));

        if (hostLost && node.isRunning()) {
            String hostName = peer.getName();
            stopNode();
            if (viewListener != null) {
                viewListener.onHostDisconnected(hostName);
            }
            return;
        }

        if (peer.isHandshakeDone()) {
            String notice = peer.getName() + " keluar / terputus dari jaringan.";
            fireLog(notice, false);
            if (currentRoomId != null) {
                Message sys = Message.system(notice, TimeFormatter.nowChat(), false);
                appendHistory(currentRoomId, sys);
                fireRoomMessage(currentRoomId, sys);
            }
        }
        if (viewListener != null) viewListener.onPeersUpdated(node.getConnectedPeers());
    }

    @Override
    public void onPacket(Peer peer, Map<String, Object> data) {
        String type = JsonUtil.str(data, "type");

        switch (type) {
            case "HOST_SHUTDOWN":
                handleHostShutdown(peer, data);
                break;
            case "ROOM_EVENT":
                handleRoomEvent(peer, data);
                break;
            case "CHAT_INVITE":
                handleChatInvite(peer, data);
                break;
            case "CODE_REQUEST":
                handleCodeRequest(peer, data);
                break;
            case "GROUP_ANNOUNCE":
                handleGroupAnnounce(data);
                break;
            case "GROUP_JOIN_REQ":
                handleGroupJoinReq(peer, data);
                break;
            case "GROUP_JOIN_OK":
                handleGroupJoinOk(data);
                break;
            case "GROUP_JOIN_ERR":
                fireLog(JsonUtil.str(data, "text"), true);
                break;
            case "GROUP_DELETE":
                handleGroupDelete(data);
                break;
            case "CHAT":
                handleIncomingChat(peer, data);
                break;
            case "IMAGE":
                handleIncomingImage(peer, data);
                break;
            case "FILE":
                handleIncomingFile(peer, data);
                break;
            case "VOICE":
                handleIncomingVoice(peer, data);
                break;
            case "VIDEO_FRAME":
                handleIncomingVideoFrame(peer, data);
                break;
            case "CALL_INVITE":
                handleCallInvite(peer, data);
                break;
            case "CALL_ACCEPT":
                handleCallAccept(peer, data);
                break;
            case "CALL_REJECT":
                handleCallReject(peer, data);
                break;
            case "CALL_END":
                handleCallEnd(peer, data);
                break;
            default:
                break;
        }
    }

    private void handleHostShutdown(Peer peer, Map<String, Object> data) {
        if (isHostMode) return;
        String hostName = JsonUtil.str(data, "hostName");
        if (hostName.isEmpty()) hostName = peer.getName();
        stopNode();
        if (viewListener != null) {
            viewListener.onHostDisconnected(hostName);
        }
    }

    private void handleRoomEvent(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String action = JsonUtil.str(data, "action");
        String userName = JsonUtil.str(data, "userName");
        if (userName.isEmpty()) userName = peer.getName();
        if (roomId.isEmpty()) return;

        String text;
        if ("LEAVE".equals(action)) {
            text = userName + " keluar dari room chat.";
        } else if ("VOICE_ON".equals(action)) {
            text = userName + " mengaktifkan Voice Chat (VChat).";
        } else if ("VOICE_OFF".equals(action)) {
            text = userName + " mematikan Voice Chat (VChat).";
        } else {
            text = userName + " masuk ke room chat.";
        }
        Message sys = Message.system(text, TimeFormatter.nowChat(), false);
        appendHistory(roomId, sys);
        if (roomId.equals(currentRoomId)) {
            fireRoomMessage(roomId, sys);
        }
    }

    private void handleChatInvite(Peer peer, Map<String, Object> data) {
        String fromId = JsonUtil.str(data, "fromId");
        String fromName = JsonUtil.str(data, "fromName");
        String roomId = JsonUtil.str(data, "roomId");
        if (fromId.isEmpty()) fromId = peer.getNodeId();
        if (fromName.isEmpty()) fromName = peer.getName();

        if (roomId.equals(currentRoomId)) return;

        String key = NotificationItem.KIND_CHAT_INVITE + ":" + fromId;
        NotificationItem item = new NotificationItem(
                key, NotificationItem.KIND_CHAT_INVITE, fromId, fromName, roomId, "",
                fromName + " ingin memulai chat dengan Anda."
        );
        notifications.put(key, item);
        fireNotificationsUpdated(item);
    }

    private void handleCodeRequest(Peer peer, Map<String, Object> data) {
        String fromId = JsonUtil.str(data, "fromId");
        String fromName = JsonUtil.str(data, "fromName");
        String groupId = JsonUtil.str(data, "groupId");
        String groupName = JsonUtil.str(data, "groupName");
        if (fromId.isEmpty()) fromId = peer.getNodeId();
        if (fromName.isEmpty()) fromName = peer.getName();

        String pmRoomId = makePrivateRoomId(Session.getNodeId(), fromId);
        Message sys = Message.system(fromName + " meminta kode join untuk grup '" + groupName + "'.", TimeFormatter.nowChat(), false);
        appendHistory(pmRoomId, sys);
        if (pmRoomId.equals(currentRoomId)) {
            fireRoomMessage(pmRoomId, sys);
        } else {
            String key = NotificationItem.KIND_CODE_REQUEST + ":" + fromId + ":" + groupId;
            NotificationItem item = new NotificationItem(
                    key, NotificationItem.KIND_CODE_REQUEST, fromId, fromName, pmRoomId, groupId,
                    fromName + " meminta kode join grup '" + groupName + "'."
            );
            notifications.put(key, item);
            fireNotificationsUpdated(item);
        }
    }

    private void handleGroupAnnounce(Map<String, Object> data) {
        String groupId = JsonUtil.str(data, "groupId");
        String groupName = JsonUtil.str(data, "groupName");
        String adminId = JsonUtil.str(data, "adminId");
        String adminName = JsonUtil.str(data, "adminName");
        if (groupId.isEmpty() || groupName.isEmpty()) return;

        GroupRoom existing = groups.get(groupId);
        if (existing == null) {
            GroupRoom g = new GroupRoom(groupId, groupName, adminId, adminName, "", false);
            applyMembersFromPacket(g, data.get("memberIds"));
            g.setJoined(g.hasMember(Session.getNodeId()));
            groups.put(groupId, g);
        } else {
            applyMembersFromPacket(existing, data.get("memberIds"));
            if (existing.hasMember(Session.getNodeId())) existing.setJoined(true);
        }
        fireGroupsUpdated();
    }

    private void handleGroupJoinReq(Peer peer, Map<String, Object> data) {
        String groupId = JsonUtil.str(data, "groupId");
        String code = JsonUtil.str(data, "joinCode").trim().toUpperCase();
        String fromId = JsonUtil.str(data, "fromId");
        String fromName = JsonUtil.str(data, "fromName");
        if (fromId.isEmpty()) fromId = peer.getNodeId();
        if (fromName.isEmpty()) fromName = peer.getName();

        GroupRoom group = groups.get(groupId);
        if (group == null || !group.isAdmin(Session.getNodeId())) {
            node.sendToNode(fromId, JsonUtil.obj("type", "GROUP_JOIN_ERR", "text", "Grup tidak ditemukan atau sudah dihapus."));
            return;
        }

        if (group.hasMember(fromId) || code.equals(group.getJoinCode())) {
            group.getMemberIds().add(fromId);
            node.sendToNode(fromId, JsonUtil.obj(
                    "type", "GROUP_JOIN_OK",
                    "groupId", group.getId(),
                    "groupName", group.getName(),
                    "adminId", group.getAdminId(),
                    "adminName", group.getAdminName(),
                    "memberIds", new ArrayList<>(group.getMemberIds())
            ));
            broadcastGroupAnnounce(group);
            fireGroupsUpdated();

            Message joinedMsg = Message.system(fromName + " bergabung ke grup.", TimeFormatter.nowChat(), false);
            appendHistory(groupId, joinedMsg);
            if (groupId.equals(currentRoomId)) {
                fireRoomMessage(groupId, joinedMsg);
            }
        } else {
            node.sendToNode(fromId, JsonUtil.obj(
                    "type", "GROUP_JOIN_ERR",
                    "text", "Kode join grup salah! Silakan minta kode dari admin grup."
            ));
        }
    }

    private void handleGroupJoinOk(Map<String, Object> data) {
        String groupId = JsonUtil.str(data, "groupId");
        String groupName = JsonUtil.str(data, "groupName");
        String adminId = JsonUtil.str(data, "adminId");
        String adminName = JsonUtil.str(data, "adminName");

        GroupRoom group = groups.get(groupId);
        if (group == null) {
            group = new GroupRoom(groupId, groupName, adminId, adminName, "", true);
            groups.put(groupId, group);
        }
        group.setJoined(true);
        applyMembersFromPacket(group, data.get("memberIds"));
        group.getMemberIds().add(Session.getNodeId());
        fireGroupsUpdated();

        appendHistory(groupId, Message.system(
                "Berhasil bergabung ke grup '" + group.getName() + "'. Selanjutnya bisa masuk tanpa kode.",
                TimeFormatter.nowChat(), false));
        openGroupRoomInternal(group);
    }

    private void handleGroupDelete(Map<String, Object> data) {
        String groupId = JsonUtil.str(data, "groupId");
        String groupName = JsonUtil.str(data, "groupName");
        String adminId = JsonUtil.str(data, "adminId");

        GroupRoom group = groups.get(groupId);
        if (group != null && !group.getAdminId().equals(adminId)) return;

        groups.remove(groupId);
        roomHistories.remove(groupId);
        clearNotificationsForRoom(groupId);
        if (groupId.equals(currentRoomId)) {
            currentRoomId = null;
        }
        fireGroupsUpdated();
        if (viewListener != null) {
            viewListener.onGroupDeleted(groupId, groupName);
        }
    }

    private void handleIncomingChat(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String senderId = JsonUtil.str(data, "senderId");
        String sender = JsonUtil.str(data, "sender");
        if (senderId.isEmpty()) senderId = peer.getNodeId();
        if (sender.isEmpty()) sender = peer.getName();

        String plain = cryptoService.decrypt(
                JsonUtil.str(data, "ct"), JsonUtil.str(data, "nonce"), JsonUtil.str(data, "mac"), peer.getSharedKey()
        );
        boolean ok = (plain != null);
        String body = ok ? plain : "[!] Gagal dekripsi / MAC tidak valid";

        if (roomId.isEmpty()) roomId = makePrivateRoomId(Session.getNodeId(), senderId);

        Message msg = Message.chat(sender, peer.getIp(), body, TimeFormatter.nowChat(), false, ok);
        appendHistory(roomId, msg);
        deliverOrNotify(roomId, senderId, sender, body, msg);
    }

    private void handleIncomingImage(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String senderId = JsonUtil.str(data, "senderId");
        String sender = JsonUtil.str(data, "sender");
        String fileName = JsonUtil.str(data, "fileName");
        if (senderId.isEmpty()) senderId = peer.getNodeId();
        if (sender.isEmpty()) sender = peer.getName();
        if (roomId.isEmpty()) roomId = makePrivateRoomId(Session.getNodeId(), senderId);

        String plainB64 = cryptoService.decrypt(
                JsonUtil.str(data, "ct"), JsonUtil.str(data, "nonce"), JsonUtil.str(data, "mac"), peer.getSharedKey()
        );
        if (plainB64 == null) {
            Message err = Message.chat(sender, peer.getIp(), "[!] Gagal dekripsi gambar", TimeFormatter.nowChat(), false, false);
            appendHistory(roomId, err);
            if (roomId.equals(currentRoomId)) fireRoomMessage(roomId, err);
            return;
        }
        try {
            byte[] imgBytes = Base64.getDecoder().decode(plainB64);
            Message msg = Message.image(sender, peer.getIp(), "", imgBytes, fileName, TimeFormatter.nowChat(), false, true);
            appendHistory(roomId, msg);
            deliverOrNotify(roomId, senderId, sender, "[Gambar: " + fileName + "]", msg);
        } catch (IllegalArgumentException e) {
            fireLog("Gambar rusak dari " + sender, true);
        }
    }

    private void handleIncomingFile(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String senderId = JsonUtil.str(data, "senderId");
        String sender = JsonUtil.str(data, "sender");
        String fileName = JsonUtil.str(data, "fileName");
        if (senderId.isEmpty()) senderId = peer.getNodeId();
        if (sender.isEmpty()) sender = peer.getName();
        if (roomId.isEmpty()) roomId = makePrivateRoomId(Session.getNodeId(), senderId);

        String plainB64 = cryptoService.decrypt(
                JsonUtil.str(data, "ct"), JsonUtil.str(data, "nonce"), JsonUtil.str(data, "mac"), peer.getSharedKey()
        );
        if (plainB64 == null) {
            Message err = Message.chat(sender, peer.getIp(), "[!] Gagal dekripsi file", TimeFormatter.nowChat(), false, false);
            appendHistory(roomId, err);
            if (roomId.equals(currentRoomId)) fireRoomMessage(roomId, err);
            return;
        }
        try {
            byte[] fileBytes = Base64.getDecoder().decode(plainB64);
            Message msg = Message.file(sender, peer.getIp(), fileBytes, fileName, TimeFormatter.nowChat(), false, true);
            appendHistory(roomId, msg);
            deliverOrNotify(roomId, senderId, sender, "[File: " + fileName + "]", msg);
        } catch (IllegalArgumentException e) {
            fireLog("File rusak dari " + sender, true);
        }
    }

    private void handleIncomingVoice(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String plainPcmB64 = cryptoService.decrypt(
                JsonUtil.str(data, "ct"), JsonUtil.str(data, "nonce"), JsonUtil.str(data, "mac"), peer.getSharedKey()
        );
        if (plainPcmB64 != null) {
            voiceChatService.playIncomingChunk(plainPcmB64);
        }
    }

    private void handleIncomingVideoFrame(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String sender = JsonUtil.str(data, "sender");
        if (sender.isEmpty()) sender = peer.getName();
        String plainB64 = cryptoService.decrypt(
                JsonUtil.str(data, "ct"), JsonUtil.str(data, "nonce"), JsonUtil.str(data, "mac"), peer.getSharedKey()
        );
        if (plainB64 != null && viewListener != null) {
            try {
                byte[] jpeg = Base64.getDecoder().decode(plainB64);
                viewListener.onRemoteVideoFrame(roomId, sender, jpeg);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private void handleCallInvite(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String fromId = JsonUtil.str(data, "fromId");
        String fromName = JsonUtil.str(data, "fromName");
        boolean isVideo = "VIDEO".equalsIgnoreCase(JsonUtil.str(data, "callType"));
        if (fromId.isEmpty()) fromId = peer.getNodeId();
        if (fromName.isEmpty()) fromName = peer.getName();
        if (viewListener != null) {
            viewListener.onIncomingCall(roomId, fromId, fromName, isVideo);
        }
    }

    private void handleCallAccept(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String fromName = JsonUtil.str(data, "fromName");
        boolean isVideo = "VIDEO".equalsIgnoreCase(JsonUtil.str(data, "callType"));
        if (fromName.isEmpty()) fromName = peer.getName();
        startCallMedia(roomId);
        if (viewListener != null) {
            viewListener.onCallAccepted(roomId, fromName, isVideo);
        }
    }

    private void handleCallReject(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String fromName = JsonUtil.str(data, "fromName");
        if (fromName.isEmpty()) fromName = peer.getName();
        voiceChatService.stopAll();
        if (viewListener != null) {
            viewListener.onCallRejected(roomId, fromName);
        }
    }

    private void handleCallEnd(Peer peer, Map<String, Object> data) {
        String roomId = JsonUtil.str(data, "roomId");
        String fromName = JsonUtil.str(data, "fromName");
        if (fromName.isEmpty()) fromName = peer.getName();
        voiceChatService.stopAll();
        if (viewListener != null) {
            viewListener.onCallEnded(roomId, fromName);
        }
    }

    private void deliverOrNotify(String roomId, String senderId, String sender, String preview, Message msg) {
        if (roomId.equals(currentRoomId)) {
            fireRoomMessage(roomId, msg);
        } else if (roomId.startsWith("pm:")) {
            String key = NotificationItem.KIND_PRIVATE_MSG + ":" + senderId;
            NotificationItem notif = new NotificationItem(
                    key, NotificationItem.KIND_PRIVATE_MSG, senderId, sender, roomId, "",
                    "Pesan baru dari " + sender + ": " + truncate(preview, 28)
            );
            notifications.put(key, notif);
            fireNotificationsUpdated(notif);
        } else if (roomId.startsWith("grp:")) {
            GroupRoom g = groups.get(roomId);
            String gName = g != null ? g.getName() : "Grup";
            String key = NotificationItem.KIND_GROUP_MSG + ":" + roomId;
            NotificationItem notif = new NotificationItem(
                    key, NotificationItem.KIND_GROUP_MSG, senderId, sender, roomId, roomId,
                    "[" + gName + "] " + sender + ": " + truncate(preview, 26)
            );
            notifications.put(key, notif);
            fireNotificationsUpdated(notif);
        }
    }

    // ==================== HELPERS ====================

    private void openGroupRoomInternal(GroupRoom group) {
        if (currentRoomId != null && !currentRoomId.equals(group.getId())) {
            sendRoomEvent(currentRoomId, "LEAVE");
        }
        currentRoomId = group.getId();
        currentPrivateTargetNodeId = null;
        clearNotificationsForRoom(group.getId());
        sendRoomEvent(group.getId(), "ENTER");

        boolean isAdmin = group.isAdmin(Session.getNodeId());
        String subtitle = isAdmin
                ? "Anda Admin Grup • E2EE Aktif"
                : "Admin: " + group.getAdminName() + " • E2EE Aktif";

        List<Message> history = getOrCreateHistory(group.getId());
        if (viewListener != null) {
            viewListener.onRoomOpened(
                    group.getId(),
                    "Grup: " + group.getName(),
                    subtitle,
                    true,
                    isAdmin,
                    isAdmin ? group.getJoinCode() : "",
                    group.getId(),
                    new ArrayList<>(history),
                    ""
            );
        }
    }

    private void sendRoomEvent(String roomId, String action) {
        Map<String, Object> payload = JsonUtil.obj(
                "type", "ROOM_EVENT",
                "roomId", roomId,
                "action", action,
                "userName", Session.getNodeName()
        );
        if (roomId.startsWith("pm:") && currentPrivateTargetNodeId != null) {
            node.sendToNode(currentPrivateTargetNodeId, payload);
        } else if (roomId.startsWith("grp:")) {
            GroupRoom g = groups.get(roomId);
            if (g != null) {
                for (String mid : g.getMemberIds()) {
                    if (!mid.equals(Session.getNodeId())) {
                        node.sendToNode(mid, payload);
                    }
                }
            }
        }
    }

    private static BufferedImage scaleImageIfNeeded(BufferedImage src, int maxW) {
        if (src.getWidth() <= maxW) return src;
        int newH = (int) Math.round((double) src.getHeight() * maxW / src.getWidth());
        BufferedImage dst = new BufferedImage(maxW, newH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dst.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, maxW, newH, null);
        g2.dispose();
        return dst;
    }

    private void broadcastGroupAnnounce(GroupRoom g) {
        node.broadcastRaw(JsonUtil.obj(
                "type", "GROUP_ANNOUNCE",
                "groupId", g.getId(),
                "groupName", g.getName(),
                "adminId", g.getAdminId(),
                "adminName", g.getAdminName(),
                "memberIds", new ArrayList<>(g.getMemberIds())
        ));
    }

    private void sendGroupAnnounceTo(String targetNodeId, GroupRoom g) {
        node.sendToNode(targetNodeId, JsonUtil.obj(
                "type", "GROUP_ANNOUNCE",
                "groupId", g.getId(),
                "groupName", g.getName(),
                "adminId", g.getAdminId(),
                "adminName", g.getAdminName(),
                "memberIds", new ArrayList<>(g.getMemberIds())
        ));
    }

    private void applyMembersFromPacket(GroupRoom g, Object memberIdsObj) {
        if (memberIdsObj instanceof List<?>) {
            for (Object o : (List<?>) memberIdsObj) {
                if (o != null) g.getMemberIds().add(String.valueOf(o));
            }
        }
    }

    private void clearNotificationsForRoom(String roomId) {
        boolean changed = notifications.entrySet().removeIf(e ->
                roomId.equals(e.getValue().getRoomId()) || roomId.equals(e.getValue().getGroupId()));
        if (changed) fireNotificationsUpdated(null);
    }

    private List<Message> getOrCreateHistory(String roomId) {
        return roomHistories.computeIfAbsent(roomId, k -> Collections.synchronizedList(new ArrayList<>()));
    }

    private void appendHistory(String roomId, Message msg) {
        List<Message> list = getOrCreateHistory(roomId);
        list.add(msg);
        if (list.size() > 100) list.remove(0);
    }

    private void fireLog(String text, boolean isError) {
        if (viewListener != null) viewListener.onStatusLog(text, isError);
    }

    private void fireGroupsUpdated() {
        if (viewListener != null) viewListener.onGroupsUpdated(getGroups());
    }

    private void fireNotificationsUpdated(NotificationItem latest) {
        if (viewListener != null) viewListener.onNotificationsUpdated(getNotifications(), latest);
    }

    private void fireRoomMessage(String roomId, Message msg) {
        if (viewListener != null) viewListener.onRoomMessage(roomId, msg);
    }

    private static String makePrivateRoomId(String idA, String idB) {
        return (idA.compareTo(idB) <= 0) ? ("pm:" + idA + ":" + idB) : ("pm:" + idB + ":" + idA);
    }

    private static String generateJoinCode(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        return sb.toString();
    }

    private static String randomHex(int byteLen) {
        byte[] b = new byte[byteLen];
        RANDOM.nextBytes(b);
        StringBuilder sb = new StringBuilder(byteLen * 2);
        for (byte x : b) sb.append(String.format("%02x", x & 0xff));
        return sb.toString();
    }

    private static String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }
}
