package vn.edu.course.chat.models;

import java.util.HashMap;
import java.util.Map;

public class MessageModel {
    public static final String TYPE_TEXT = "text";
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_VIDEO = "video";
    public static final String TYPE_AUDIO = "audio";
    public static final String TYPE_FILE = "file";

    public static final String STATUS_SENT = "sent";
    public static final String STATUS_DELIVERED = "delivered";
    public static final String STATUS_SEEN = "seen";

    private String messageId = "";
    private String message = "";
    private String senderId = "";
    private String senderName = "";
    private String messageType = TYPE_TEXT;
    private String mediaUrl = "";
    private String fileName = "";
    private long fileSize = 0;
    private long timeStamp = System.currentTimeMillis();

    private String status = STATUS_SENT;
    private Map<String, Boolean> readBy = new HashMap<>();
    private Map<String, String> reactions = new HashMap<>();
    private String replyToId = "";
    private String replyToSender = "";
    private String replyToText = "";
    private boolean edited = false;
    private boolean recalled = false;
    private Map<String, Boolean> deletedFor = new HashMap<>();

    public MessageModel() {
    }

    public MessageModel(String message, String senderId) {
        this.message = message;
        this.senderId = senderId;
        this.timeStamp = System.currentTimeMillis();
    }

    public MessageModel(String message, String senderId, long timeStamp) {
        this.message = message;
        this.senderId = senderId;
        this.timeStamp = timeStamp;
    }

    public MessageModel(String message, String senderId, String senderName, long timeStamp) {
        this.message = message;
        this.senderId = senderId;
        this.senderName = senderName != null ? senderName : "";
        this.timeStamp = timeStamp;
    }

    public MessageModel(String message, String senderId, String senderName,
                        String messageType, String mediaUrl, String fileName,
                        long fileSize, long timeStamp) {
        this.message = message != null ? message : "";
        this.senderId = senderId != null ? senderId : "";
        this.senderName = senderName != null ? senderName : "";
        this.messageType = messageType != null ? messageType : TYPE_TEXT;
        this.mediaUrl = mediaUrl != null ? mediaUrl : "";
        this.fileName = fileName != null ? fileName : "";
        this.fileSize = fileSize;
        this.timeStamp = timeStamp;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public long getTimeStamp() {
        return timeStamp;
    }

    public void setTimeStamp(long timeStamp) {
        this.timeStamp = timeStamp;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Map<String, Boolean> getReadBy() {
        return readBy;
    }

    public void setReadBy(Map<String, Boolean> readBy) {
        this.readBy = readBy != null ? readBy : new HashMap<>();
    }

    public Map<String, String> getReactions() {
        return reactions;
    }

    public void setReactions(Map<String, String> reactions) {
        this.reactions = reactions != null ? reactions : new HashMap<>();
    }

    public String getReplyToId() {
        return replyToId;
    }

    public void setReplyToId(String replyToId) {
        this.replyToId = replyToId != null ? replyToId : "";
    }

    public String getReplyToSender() {
        return replyToSender;
    }

    public void setReplyToSender(String replyToSender) {
        this.replyToSender = replyToSender != null ? replyToSender : "";
    }

    public String getReplyToText() {
        return replyToText;
    }

    public void setReplyToText(String replyToText) {
        this.replyToText = replyToText != null ? replyToText : "";
    }

    public boolean isEdited() {
        return edited;
    }

    public void setEdited(boolean edited) {
        this.edited = edited;
    }

    public boolean isRecalled() {
        return recalled;
    }

    public void setRecalled(boolean recalled) {
        this.recalled = recalled;
    }

    public Map<String, Boolean> getDeletedFor() {
        return deletedFor;
    }

    public void setDeletedFor(Map<String, Boolean> deletedFor) {
        this.deletedFor = deletedFor != null ? deletedFor : new HashMap<>();
    }
}
