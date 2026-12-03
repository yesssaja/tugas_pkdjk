package com.p2pchat.network;

import com.p2pchat.model.GroupRoom;
import com.p2pchat.model.Message;
import com.p2pchat.model.NotificationItem;
import com.p2pchat.model.Peer;

import java.util.List;

/**
 * Callback event dari layer jaringan/service P2P ke layer View (GUI).
 */
public interface P2PListener {
    void onNodeStarted(int port);
    void onNodeStopped();
    void onHostDisconnected(String hostName);
    void onStatusLog(String text, boolean isError);
    void onPeersUpdated(List<Peer> peers);
    void onGroupsUpdated(List<GroupRoom> groups);
    void onNotificationsUpdated(List<NotificationItem> notifications, NotificationItem latest);
    void onRoomOpened(String roomId, String title, String subtitle, boolean isGroup,
                      boolean isAdmin, String joinCode, String groupId,
                      List<Message> history, String draftText);
    void onRoomMessage(String roomId, Message message);
    void onGroupDeleted(String groupId, String groupName);

    // Event Panggilan Telfon (Voice Call) & Video Call (VC)
    void onIncomingCall(String roomId, String callerId, String callerName, boolean isVideo);
    void onCallAccepted(String roomId, String peerName, boolean isVideo);
    void onCallRejected(String roomId, String peerName);
    void onCallEnded(String roomId, String peerName);
    void onRemoteVideoFrame(String roomId, String senderName, byte[] jpegBytes);
}
