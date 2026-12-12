package vn.edu.course.chat.models;

import java.util.ArrayList;

public class ChatRoomModel {
    private String chatRoomId;
    private ArrayList<String> userIds;
    private long lastMessageTimeStamp;
    private String lastMessageSenderId;
    private String lastMessage;
    private boolean isGroup;
    private String groupName;
    private String adminId;
    private String pinnedMessageId;
    private String pinnedMessageText;

    public ChatRoomModel() {
        this.chatRoomId = "";
        this.userIds = new ArrayList<>();
        this.lastMessageTimeStamp = System.currentTimeMillis();
        this.lastMessageSenderId = "";
        this.lastMessage = "";
        this.isGroup = false;
        this.groupName = "";
        this.adminId = "";
        this.pinnedMessageId = "";
        this.pinnedMessageText = "";
    }

    public ChatRoomModel(String chatRoomId, ArrayList<String> userIds, long lastMessageTimeStamp, String lastMessageSenderId) {
        this.chatRoomId = chatRoomId;
        this.userIds = userIds;
        this.lastMessageTimeStamp = lastMessageTimeStamp;
        this.lastMessageSenderId = lastMessageSenderId;
        this.lastMessage = "";
        this.isGroup = false;
        this.groupName = "";
        this.pinnedMessageId = "";
        this.pinnedMessageText = "";
    }

    public ChatRoomModel(String chatRoomId, ArrayList<String> userIds, long lastMessageTimeStamp,
                         String lastMessageSenderId, String lastMessage, boolean isGroup, String groupName) {
        this.chatRoomId = chatRoomId;
        this.userIds = userIds;
        this.lastMessageTimeStamp = lastMessageTimeStamp;
        this.lastMessageSenderId = lastMessageSenderId;
        this.lastMessage = lastMessage != null ? lastMessage : "";
        this.isGroup = isGroup;
        this.groupName = groupName != null ? groupName : "";
        this.pinnedMessageId = "";
        this.pinnedMessageText = "";
    }

    public ChatRoomModel(long lastMessageTimeStamp, String lastMessageSenderId) {
        this.lastMessageTimeStamp = lastMessageTimeStamp;
        this.lastMessageSenderId = lastMessageSenderId;
        this.lastMessage = "";
        this.isGroup = false;
        this.groupName = "";
        this.pinnedMessageId = "";
        this.pinnedMessageText = "";
    }

    public String getChatRoomId() {
        return chatRoomId;
    }

    public void setChatRoomId(String chatRoomId) {
        this.chatRoomId = chatRoomId;
    }

    public ArrayList<String> getUserIds() {
        return userIds;
    }

    public void setUserIds(ArrayList<String> userIds) {
        this.userIds = userIds;
    }

    public long getLastMessageTimeStamp() {
        return lastMessageTimeStamp;
    }

    public void setLastMessageTimeStamp(long lastMessageTimeStamp) {
        this.lastMessageTimeStamp = lastMessageTimeStamp;
    }

    public String getLastMessageSenderId() {
        return lastMessageSenderId;
    }

    public void setLastMessageSenderId(String lastMessageSenderId) {
        this.lastMessageSenderId = lastMessageSenderId;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public boolean isGroup() {
        return isGroup;
    }

    public void setGroup(boolean group) {
        isGroup = group;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getAdminId() {
        return adminId;
    }

    public void setAdminId(String adminId) {
        this.adminId = adminId;
    }

    public String getPinnedMessageId() {
        return pinnedMessageId;
    }

    public void setPinnedMessageId(String pinnedMessageId) {
        this.pinnedMessageId = pinnedMessageId;
    }

    public String getPinnedMessageText() {
        return pinnedMessageText;
    }

    public void setPinnedMessageText(String pinnedMessageText) {
        this.pinnedMessageText = pinnedMessageText;
    }
}
