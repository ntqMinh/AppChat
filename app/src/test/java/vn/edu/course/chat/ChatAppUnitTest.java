package vn.edu.course.chat;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

import vn.edu.course.chat.activities.SearchUserActivity;
import vn.edu.course.chat.models.ChatRoomModel;
import vn.edu.course.chat.models.MessageModel;
import vn.edu.course.chat.models.Users;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ChatAppUnitTest {

    @Test
    public void normalizePhoneNumber_handlesFormatsCorrectly() {
        assertEquals("0912345678", Utils.normalizePhoneNumber("091 234 5678"));
        assertEquals("0912345678", Utils.normalizePhoneNumber("+84 912-345-678"));
        assertEquals("0912345678", Utils.normalizePhoneNumber("84912345678"));
        assertEquals("", Utils.normalizePhoneNumber(null));
        assertEquals("", Utils.normalizePhoneNumber(""));
    }

    @Test
    public void getChatRoomId_isSymmetricRegardlessOfOrder() {
        String id1 = Utils.getChatRoomId("userA", "userB");
        String id2 = Utils.getChatRoomId("userB", "userA");
        assertEquals("userA_userB", id1);
        assertEquals(id1, id2);
    }

    @Test
    public void formatTimestamp_handlesInvalidAndValidTimestamps() {
        assertEquals("", Utils.formatTimestamp(0));
        assertEquals("", Utils.formatTimestamp(-100));
        assertFalse(Utils.formatTimestamp(System.currentTimeMillis()).isEmpty());
    }

    @Test
    public void chatRoomModel_supportsDirectAndGroupRooms() {
        ArrayList<String> members = new ArrayList<>(Arrays.asList("u1", "u2", "u3"));
        ChatRoomModel groupRoom = new ChatRoomModel(
                "room1", members, 1700000000000L, "u1", "Hello group", true, "Study Group");

        assertEquals("room1", groupRoom.getChatRoomId());
        assertEquals(3, groupRoom.getUserIds().size());
        assertEquals("Hello group", groupRoom.getLastMessage());
        assertTrue(groupRoom.isGroup());
        assertEquals("Study Group", groupRoom.getGroupName());
    }

    @Test
    public void messageModel_andUsers_storeFieldsCorrectly() {
        MessageModel msg = new MessageModel("Hi!", "u1", "Alice", 123456L);
        assertEquals("Hi!", msg.getMessage());
        assertEquals("u1", msg.getSenderId());
        assertEquals("Alice", msg.getSenderName());
        assertEquals(MessageModel.TYPE_TEXT, msg.getMessageType());
        assertEquals(123456L, msg.getTimeStamp());

        MessageModel fileMsg = new MessageModel(
                "[File] doc.pdf", "u1", "Alice",
                MessageModel.TYPE_FILE, "https://example.com/doc.pdf", "doc.pdf", 2048L, 123456L);
        assertEquals(MessageModel.TYPE_FILE, fileMsg.getMessageType());
        assertEquals("doc.pdf", fileMsg.getFileName());
        assertEquals(2048L, fileMsg.getFileSize());

        Users user = new Users("u1", "0912345678", "Alice", "https://example.com/a.jpg");
        assertEquals("u1", user.getUid());
        assertEquals("0912345678", user.getPhoneNumber());
        assertEquals("Alice", user.getUserName());
        assertEquals("https://example.com/a.jpg", user.getAvatarUrl());
    }

    @Test
    public void supabaseStorageHelper_formatsSizeAndEncodesPath() {
        assertEquals("", SupabaseStorageHelper.formatFileSize(0));
        assertEquals("512 B", SupabaseStorageHelper.formatFileSize(512));
        assertEquals("2.0 KB", SupabaseStorageHelper.formatFileSize(2048));
        assertEquals("1.5 MB", SupabaseStorageHelper.formatFileSize(1572864));
        assertEquals("chat_media/room1/my%20file.pdf",
                SupabaseStorageHelper.encodeStoragePath("chat_media/room1/my file.pdf"));
    }

    @Test
    public void messageModel_supportsInteractionsAndReadReceipts() {
        MessageModel msg = new MessageModel("Original", "u1", "Alice", 1000L);
        msg.setMessageId("m1");
        msg.getReactions().put("u2", "👍");
        msg.getReadBy().put("u2", true);
        msg.setReplyToId("m0");
        msg.setReplyToSender("Bob");
        msg.setReplyToText("Hello");
        msg.setEdited(true);
        msg.setRecalled(false);

        assertEquals("m1", msg.getMessageId());
        assertEquals("👍", msg.getReactions().get("u2"));
        assertTrue(Boolean.TRUE.equals(msg.getReadBy().get("u2")));
        assertEquals("Bob", msg.getReplyToSender());
        assertTrue(msg.isEdited());
        assertFalse(msg.isRecalled());
    }

    @Test
    public void searchQuery_detectsPhoneVsName_andGroupAdmin() {
        assertTrue(SearchUserActivity.isPhoneQuery("0912345678"));
        assertTrue(SearchUserActivity.isPhoneQuery("+84 912 345 678"));
        assertFalse(SearchUserActivity.isPhoneQuery("Nguyen Van A"));
        assertFalse(SearchUserActivity.isPhoneQuery(""));

        ChatRoomModel room = new ChatRoomModel();
        room.setAdminId("admin_uid");
        assertEquals("admin_uid", room.getAdminId());
    }
}
