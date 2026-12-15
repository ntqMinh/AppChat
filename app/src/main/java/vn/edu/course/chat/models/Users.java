package vn.edu.course.chat.models;

public class Users {

    private String uid;
    private String phoneNumber;
    private String email;
    private String userName;
    private String avatarUrl;
    private boolean online;
    private long lastSeen;

    public Users() {
        this.email = "";
        this.avatarUrl = "";
        this.online = false;
        this.lastSeen = 0;
    }

    public Users(String uid, String phoneNumber, String userName) {
        this.uid = uid;
        this.phoneNumber = phoneNumber;
        this.email = "";
        this.userName = userName;
        this.avatarUrl = "";
        this.online = false;
        this.lastSeen = 0;
    }

    public Users(String uid, String phoneNumber, String userName, String avatarUrl) {
        this.uid = uid;
        this.phoneNumber = phoneNumber;
        this.email = "";
        this.userName = userName;
        this.avatarUrl = avatarUrl != null ? avatarUrl : "";
        this.online = false;
        this.lastSeen = 0;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long lastSeen) {
        this.lastSeen = lastSeen;
    }
}
