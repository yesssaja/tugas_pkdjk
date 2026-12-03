package com.p2pchat.model;

/**
 * Model notifikasi real-time (ajakan chat pribadi, pesan baru, permintaan kode grup).
 */
public class NotificationItem {
    public static final String KIND_CHAT_INVITE = "chat_invite";
    public static final String KIND_PRIVATE_MSG = "private_msg";
    public static final String KIND_GROUP_MSG = "group_msg";
    public static final String KIND_CODE_REQUEST = "code_request";

    private final String key;
    private final String kind;
    private final String fromId;
    private final String fromName;
    private final String roomId;
    private final String groupId;
    private final String text;

    public NotificationItem(String key, String kind, String fromId, String fromName,
                            String roomId, String groupId, String text) {
        this.key = key;
        this.kind = kind;
        this.fromId = fromId;
        this.fromName = fromName;
        this.roomId = roomId;
        this.groupId = groupId;
        this.text = text;
    }

    public String getKey() { return key; }
    public String getKind() { return kind; }
    public String getFromId() { return fromId; }
    public String getFromName() { return fromName; }
    public String getRoomId() { return roomId; }
    public String getGroupId() { return groupId; }
    public String getText() { return text; }
}
