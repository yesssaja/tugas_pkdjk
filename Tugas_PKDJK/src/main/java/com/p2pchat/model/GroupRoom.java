package com.p2pchat.model;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Model grup chat P2P dengan kode gabung yang hanya diketahui oleh admin.
 */
public class GroupRoom {
    private final String id;
    private final String name;
    private final String adminId;
    private final String adminName;
    private final String joinCode; // Hanya terisi pada perangkat Admin
    private boolean joined;        // True jika perangkat ini sudah masuk grup (tidak perlu kode lagi)
    private final Set<String> memberIds = new LinkedHashSet<>();

    public GroupRoom(String id, String name, String adminId, String adminName, String joinCode, boolean joined) {
        this.id = id;
        this.name = name;
        this.adminId = adminId;
        this.adminName = adminName;
        this.joinCode = joinCode == null ? "" : joinCode;
        this.joined = joined;
        if (adminId != null && !adminId.isEmpty()) {
            this.memberIds.add(adminId);
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAdminId() { return adminId; }
    public String getAdminName() { return adminName; }
    public String getJoinCode() { return joinCode; }
    public boolean isJoined() { return joined; }
    public void setJoined(boolean joined) { this.joined = joined; }
    public Set<String> getMemberIds() { return memberIds; }

    public boolean isAdmin(String myNodeId) {
        return myNodeId != null && myNodeId.equals(adminId);
    }

    public boolean hasMember(String nodeId) {
        return nodeId != null && memberIds.contains(nodeId);
    }
}
