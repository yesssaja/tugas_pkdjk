package com.p2pchat.model;

/**
 * Model data pesan chat (teks, gambar E2EE, file lampiran E2EE, maupun event sistem).
 */
public class Message {
    private final String sender;
    private final String ip;
    private final String text;
    private final String time;
    private final boolean self;
    private final boolean system;
    private final boolean error;
    private final boolean encrypted;
    private final byte[] imageBytes;
    private final String imageName;
    private final byte[] fileBytes;
    private final String fileName;

    private Message(String sender, String ip, String text, String time,
                    boolean self, boolean system, boolean error, boolean encrypted,
                    byte[] imageBytes, String imageName, byte[] fileBytes, String fileName) {
        this.sender = sender;
        this.ip = ip;
        this.text = text;
        this.time = time;
        this.self = self;
        this.system = system;
        this.error = error;
        this.encrypted = encrypted;
        this.imageBytes = imageBytes;
        this.imageName = imageName;
        this.fileBytes = fileBytes;
        this.fileName = fileName;
    }

    public static Message chat(String sender, String ip, String text, String time, boolean self, boolean encrypted) {
        return new Message(sender, ip, text, time, self, false, false, encrypted, null, null, null, null);
    }

    public static Message image(String sender, String ip, String caption, byte[] imageBytes, String imageName,
                                String time, boolean self, boolean encrypted) {
        return new Message(sender, ip, caption == null ? "" : caption, time, self, false, false, encrypted,
                imageBytes, imageName, null, null);
    }

    public static Message file(String sender, String ip, byte[] fileBytes, String fileName,
                               String time, boolean self, boolean encrypted) {
        return new Message(sender, ip, "", time, self, false, false, encrypted,
                null, null, fileBytes, fileName);
    }

    public static Message system(String text, String time, boolean error) {
        return new Message("SYSTEM", "", text, time, false, true, error, false, null, null, null, null);
    }

    public String getSender() { return sender; }
    public String getIp() { return ip; }
    public String getText() { return text; }
    public String getTime() { return time; }
    public boolean isSelf() { return self; }
    public boolean isSystem() { return system; }
    public boolean isError() { return error; }
    public boolean isEncrypted() { return encrypted; }
    public byte[] getImageBytes() { return imageBytes; }
    public String getImageName() { return imageName; }
    public boolean hasImage() { return imageBytes != null && imageBytes.length > 0; }
    public byte[] getFileBytes() { return fileBytes; }
    public String getFileName() { return fileName; }
    public boolean hasFile() { return fileBytes != null && fileBytes.length > 0; }
}
