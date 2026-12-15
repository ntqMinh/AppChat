package vn.edu.course.chat.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import vn.edu.course.chat.R;
import vn.edu.course.chat.SupabaseStorageHelper;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.adapters.ChatAdapter;
import vn.edu.course.chat.databinding.ActivityChatBinding;
import vn.edu.course.chat.models.ChatRoomModel;
import vn.edu.course.chat.models.MessageModel;
import vn.edu.course.chat.models.Users;

public class ChatActivity extends AppCompatActivity {

    private static final String KEY_DRAFT_MESSAGE = "draft_message";
    private static final String KEY_PENDING_MEDIA_TYPE = "pending_media_type";

    private ActivityChatBinding binding;
    private String chatRoomId = "";
    private String user2Id = "";
    private boolean isGroup = false;
    private String currentUserName = "";
    private String pendingMediaType = MessageModel.TYPE_FILE;

    private ChatAdapter adapter;
    private final List<MessageModel> allMessages = new ArrayList<>();
    private MessageModel replyingToMessage = null;
    private String pinnedMessageId = "";

    private String searchKeyword = "";
    private int filterTypeIndex = 0; // 0: All, 1: Text, 2: Image, 3: Video, 4: Audio, 5: File

    private boolean otherUserOnline = false;
    private long otherUserLastSeen = 0;
    private boolean otherUserTyping = false;

    private final Handler typingHandler = new Handler(Looper.getMainLooper());
    private Runnable stopTypingRunnable;
    private boolean isTypingLocally = false;

    private Query messagesQuery;
    private ValueEventListener messagesListener;
    private DatabaseReference roomRef;
    private ValueEventListener roomListener;
    private DatabaseReference otherUserRef;
    private ValueEventListener otherUserListener;
    private DatabaseReference typingRef;
    private ValueEventListener typingListener;
    private DatabaseReference friendCheckRef;
    private ValueEventListener friendCheckListener;

    private ActivityResultLauncher<String[]> filePickerLauncher;
    private ActivityResultLauncher<Intent> groupInfoLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        if (savedInstanceState != null) {
            pendingMediaType = savedInstanceState.getString(KEY_PENDING_MEDIA_TYPE, MessageModel.TYPE_FILE);
            String draft = savedInstanceState.getString(KEY_DRAFT_MESSAGE, "");
            if (!draft.isEmpty()) {
                binding.etMessage.setText(draft);
            }
        }

        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        handleSelectedFile(uri);
                    }
                });

        groupInfoLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        finish();
                    }
                });

        isGroup = getIntent().getBooleanExtra("isGroup", false);

        loadCurrentUserName();
        setupToolbar();
        createGetChatRoom();
        setupMessageRecycler();
        setupSearchAndFilterBar();
        setupTypingWatcher();
        observeRoomMetaAndPresence();

        binding.btnCancelReply.setOnClickListener(v -> clearReply());
        binding.btnUnpin.setOnClickListener(v -> unpinMessage());
        binding.pinnedBanner.setOnClickListener(v -> scrollToPinnedMessage());
        binding.attachBtn.setOnClickListener(v -> showAttachmentPicker());
        binding.btnOpenProfileToAdd.setOnClickListener(v -> {
            if (!user2Id.isEmpty()) {
                Intent intent = new Intent(this, UserProfileActivity.class);
                intent.putExtra("userId", user2Id);
                startActivity(intent);
            }
        });

        binding.sendBtn.setOnClickListener(v -> {
            String message = binding.etMessage.getText() != null
                    ? binding.etMessage.getText().toString().trim()
                    : "";
            if (message.isEmpty()) {
                binding.etMessage.setError(getString(R.string.enter_message_error));
            } else {
                sendTextMessage(message);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_PENDING_MEDIA_TYPE, pendingMediaType);
        if (binding != null && binding.etMessage.getText() != null) {
            outState.putString(KEY_DRAFT_MESSAGE, binding.etMessage.getText().toString());
        }
    }

    private void setupMessageRecycler() {
        adapter = new ChatAdapter(isGroup, this::showMessageActionDialog);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        binding.messageList.setLayoutManager(layoutManager);
        binding.messageList.setAdapter(adapter);

        messagesQuery = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId)
                .child("messages")
                .orderByChild("timeStamp");

        messagesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String myUid = Utils.getUserId();
                allMessages.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    MessageModel msg = child.getValue(MessageModel.class);
                    if (msg == null) continue;
                    msg.setMessageId(child.getKey() != null ? child.getKey() : "");

                    if (msg.getDeletedFor() != null && Boolean.TRUE.equals(msg.getDeletedFor().get(myUid))) {
                        continue;
                    }

                    if (!myUid.isEmpty() && msg.getSenderId() != null && !msg.getSenderId().equals(myUid)) {
                        if (msg.getReadBy() == null || !Boolean.TRUE.equals(msg.getReadBy().get(myUid))) {
                            child.getRef().child("readBy").child(myUid).setValue(true);
                            child.getRef().child("status").setValue(MessageModel.STATUS_SEEN);
                        }
                    }

                    allMessages.add(msg);
                }
                applySearchFilter(true);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        messagesQuery.addValueEventListener(messagesListener);
    }

    private void setupSearchAndFilterBar() {
        String[] filterLabels = {
                getString(R.string.filter_all),
                getString(R.string.filter_text),
                getString(R.string.media_image),
                getString(R.string.media_video),
                getString(R.string.media_audio),
                "File"
        };
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, filterLabels);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerFilterType.setAdapter(spinnerAdapter);

        binding.spinnerFilterType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterTypeIndex = position;
                applySearchFilter(false);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        binding.etSearchMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchKeyword = s != null ? s.toString().trim().toLowerCase(Locale.getDefault()) : "";
                applySearchFilter(false);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnCloseSearch.setOnClickListener(v -> {
            binding.searchBarLayout.setVisibility(View.GONE);
            binding.etSearchMessage.setText("");
            binding.spinnerFilterType.setSelection(0);
        });
    }

    private void applySearchFilter(boolean scrollToBottom) {
        List<MessageModel> filtered = new ArrayList<>();
        for (MessageModel msg : allMessages) {
            if (!matchesFilterType(msg)) continue;
            if (!searchKeyword.isEmpty() && !matchesKeyword(msg, searchKeyword)) continue;
            filtered.add(msg);
        }
        adapter.submitList(filtered);
        if (scrollToBottom && !filtered.isEmpty() && searchKeyword.isEmpty() && filterTypeIndex == 0) {
            binding.messageList.scrollToPosition(filtered.size() - 1);
        }
    }

    private boolean matchesFilterType(MessageModel msg) {
        if (filterTypeIndex == 0) return true;
        String type = msg.getMessageType() != null ? msg.getMessageType() : MessageModel.TYPE_TEXT;
        switch (filterTypeIndex) {
            case 1: return MessageModel.TYPE_TEXT.equals(type);
            case 2: return MessageModel.TYPE_IMAGE.equals(type);
            case 3: return MessageModel.TYPE_VIDEO.equals(type);
            case 4: return MessageModel.TYPE_AUDIO.equals(type);
            case 5: return MessageModel.TYPE_FILE.equals(type);
            default: return true;
        }
    }

    private boolean matchesKeyword(MessageModel msg, String kw) {
        String text = msg.getMessage() != null ? msg.getMessage().toLowerCase(Locale.getDefault()) : "";
        String file = msg.getFileName() != null ? msg.getFileName().toLowerCase(Locale.getDefault()) : "";
        return text.contains(kw) || file.contains(kw);
    }

    private void observeRoomMetaAndPresence() {
        roomRef = FirebaseDatabase.getInstance().getReference("ChatRoom").child(chatRoomId);
        roomListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ChatRoomModel room = snapshot.getValue(ChatRoomModel.class);
                if (room == null) return;
                pinnedMessageId = room.getPinnedMessageId() != null ? room.getPinnedMessageId() : "";
                String pinnedText = room.getPinnedMessageText() != null ? room.getPinnedMessageText() : "";
                if (!pinnedMessageId.isEmpty() && !pinnedText.isEmpty()) {
                    binding.pinnedBanner.setVisibility(View.VISIBLE);
                    binding.tvPinnedMessage.setText(getString(R.string.pinned_prefix, pinnedText));
                } else {
                    binding.pinnedBanner.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        roomRef.addValueEventListener(roomListener);

        typingRef = roomRef.child("typing");
        typingListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String myUid = Utils.getUserId();
                boolean someoneTyping = false;
                if (!isGroup) {
                    someoneTyping = Boolean.TRUE.equals(snapshot.child(user2Id).getValue(Boolean.class));
                } else {
                    for (DataSnapshot child : snapshot.getChildren()) {
                        if (!myUid.equals(child.getKey()) && Boolean.TRUE.equals(child.getValue(Boolean.class))) {
                            someoneTyping = true;
                            break;
                        }
                    }
                }
                otherUserTyping = someoneTyping;
                updateToolbarSubtitle();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        typingRef.addValueEventListener(typingListener);

        if (!isGroup && !user2Id.isEmpty()) {
            otherUserRef = FirebaseDatabase.getInstance()
                    .getReference("AllUsers")
                    .child("Users")
                    .child(user2Id);
            otherUserListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Users user = snapshot.getValue(Users.class);
                    if (user != null) {
                        otherUserOnline = user.isOnline();
                        otherUserLastSeen = user.getLastSeen();
                        updateToolbarSubtitle();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            };
            otherUserRef.addValueEventListener(otherUserListener);

            String myUid = Utils.getUserId();
            if (!myUid.isEmpty() && !myUid.equals(user2Id)) {
                friendCheckRef = FirebaseDatabase.getInstance()
                        .getReference("Friends")
                        .child(myUid)
                        .child(user2Id);
                friendCheckListener = new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        boolean areFriends = Boolean.TRUE.equals(snapshot.getValue(Boolean.class));
                        binding.bottomLayout.setVisibility(areFriends ? View.VISIBLE : View.GONE);
                        binding.friendRequiredBanner.setVisibility(areFriends ? View.GONE : View.VISIBLE);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                };
                friendCheckRef.addValueEventListener(friendCheckListener);
            }
        }
    }

    private void updateToolbarSubtitle() {
        if (isGroup) {
            binding.toolbar.setSubtitle(otherUserTyping ? getString(R.string.status_someone_typing) : null);
            return;
        }
        if (otherUserTyping) {
            binding.toolbar.setSubtitle(getString(R.string.status_typing));
        } else if (otherUserOnline) {
            binding.toolbar.setSubtitle(getString(R.string.status_online));
        } else if (otherUserLastSeen > 0) {
            binding.toolbar.setSubtitle(getString(R.string.status_last_seen, Utils.formatTimestamp(otherUserLastSeen)));
        } else {
            binding.toolbar.setSubtitle(null);
        }
    }

    private void setupTypingWatcher() {
        stopTypingRunnable = () -> setTypingStatus(false);
        binding.etMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s != null && s.toString().trim().length() > 0;
                typingHandler.removeCallbacks(stopTypingRunnable);
                if (hasText) {
                    if (!isTypingLocally) {
                        setTypingStatus(true);
                    }
                    typingHandler.postDelayed(stopTypingRunnable, 2500);
                } else {
                    setTypingStatus(false);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setTypingStatus(boolean typing) {
        isTypingLocally = typing;
        String myUid = Utils.getUserId();
        if (myUid.isEmpty() || chatRoomId.isEmpty()) return;
        DatabaseReference myTypingRef = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId)
                .child("typing")
                .child(myUid);
        myTypingRef.setValue(typing);
        if (typing) {
            myTypingRef.onDisconnect().setValue(false);
        }
    }

    private void showMessageActionDialog(MessageModel msg) {
        String myUid = Utils.getUserId();
        boolean isMe = msg.getSenderId() != null && msg.getSenderId().equals(myUid);

        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();

        if (!msg.isRecalled()) {
            labels.add("👍");
            actions.add(() -> toggleReaction(msg, "👍"));
            labels.add("❤️");
            actions.add(() -> toggleReaction(msg, "❤️"));
            labels.add("😂");
            actions.add(() -> toggleReaction(msg, "😂"));

            labels.add(getString(R.string.action_reply));
            actions.add(() -> startReply(msg));

            labels.add(getString(R.string.action_forward));
            actions.add(() -> showForwardDialog(msg));

            if (isMe && MessageModel.TYPE_TEXT.equals(msg.getMessageType())) {
                labels.add(getString(R.string.action_edit));
                actions.add(() -> showEditDialog(msg));
            }

            if (msg.getMessageId().equals(pinnedMessageId)) {
                labels.add(getString(R.string.action_unpin));
                actions.add(this::unpinMessage);
            } else {
                labels.add(getString(R.string.action_pin));
                actions.add(() -> pinMessage(msg));
            }
        }

        labels.add(getString(R.string.action_delete_me));
        actions.add(() -> deleteForMe(msg));

        if (isMe && !msg.isRecalled()) {
            labels.add(getString(R.string.action_recall));
            actions.add(() -> recallMessage(msg));
        }

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.action_title))
                .setItems(labels.toArray(new String[0]), (d, which) -> actions.get(which).run())
                .show();
    }

    private void toggleReaction(MessageModel msg, String emoji) {
        String myUid = Utils.getUserId();
        if (myUid.isEmpty() || msg.getMessageId().isEmpty()) return;
        DatabaseReference reactRef = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId)
                .child("messages")
                .child(msg.getMessageId())
                .child("reactions")
                .child(myUid);

        String existing = msg.getReactions() != null ? msg.getReactions().get(myUid) : null;
        if (emoji.equals(existing)) {
            reactRef.removeValue();
        } else {
            reactRef.setValue(emoji);
        }
    }

    private void startReply(MessageModel msg) {
        replyingToMessage = msg;
        String sender = msg.getSenderName() != null && !msg.getSenderName().isEmpty()
                ? msg.getSenderName()
                : "User";
        String preview = getMessagePreviewText(msg);
        binding.replyBanner.setVisibility(View.VISIBLE);
        binding.tvReplyPreview.setText(getString(R.string.replying_to, sender, preview));
    }

    private void clearReply() {
        replyingToMessage = null;
        binding.replyBanner.setVisibility(View.GONE);
    }

    private void showEditDialog(MessageModel msg) {
        EditText input = new EditText(this);
        input.setText(msg.getMessage());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.edit_message_title))
                .setView(input)
                .setPositiveButton(getString(R.string.save), (dialog, which) -> {
                    String newText = input.getText().toString().trim();
                    if (!newText.isEmpty() && !msg.getMessageId().isEmpty()) {
                        DatabaseReference msgRef = FirebaseDatabase.getInstance()
                                .getReference("ChatRoom")
                                .child(chatRoomId)
                                .child("messages")
                                .child(msg.getMessageId());
                        msgRef.child("message").setValue(newText);
                        msgRef.child("edited").setValue(true);
                    }
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void deleteForMe(MessageModel msg) {
        String myUid = Utils.getUserId();
        if (myUid.isEmpty() || msg.getMessageId().isEmpty()) return;
        FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId)
                .child("messages")
                .child(msg.getMessageId())
                .child("deletedFor")
                .child(myUid)
                .setValue(true);
    }

    private void recallMessage(MessageModel msg) {
        if (msg.getMessageId().isEmpty()) return;
        DatabaseReference msgRef = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId)
                .child("messages")
                .child(msg.getMessageId());
        msgRef.child("recalled").setValue(true);
        msgRef.child("message").setValue("");
        msgRef.child("mediaUrl").setValue("");
        msgRef.child("reactions").removeValue();
    }

    private void pinMessage(MessageModel msg) {
        if (msg.getMessageId().isEmpty()) return;
        String preview = getMessagePreviewText(msg);
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("ChatRoom").child(chatRoomId);
        ref.child("pinnedMessageId").setValue(msg.getMessageId());
        ref.child("pinnedMessageText").setValue(preview);
    }

    private void unpinMessage() {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("ChatRoom").child(chatRoomId);
        ref.child("pinnedMessageId").setValue("");
        ref.child("pinnedMessageText").setValue("");
    }

    private void scrollToPinnedMessage() {
        int pos = adapter.findPositionById(pinnedMessageId);
        if (pos >= 0) {
            binding.messageList.smoothScrollToPosition(pos);
        }
    }

    private static class ForwardTarget {
        final String roomId;
        final Users user;
        final String label;

        ForwardTarget(String roomId, Users user, String label) {
            this.roomId = roomId;
            this.user = user;
            this.label = label;
        }
    }

    private void showForwardDialog(MessageModel msg) {
        String myUid = Utils.getUserId();
        FirebaseDatabase db = FirebaseDatabase.getInstance();

        db.getReference("Friends")
                .child(myUid)
                .get()
                .addOnSuccessListener(friendSnap -> {
                    java.util.Set<String> friendIds = new java.util.HashSet<>();
                    for (DataSnapshot c : friendSnap.getChildren()) {
                        if (Boolean.TRUE.equals(c.getValue(Boolean.class))) {
                            friendIds.add(c.getKey());
                        }
                    }

                    db.getReference("AllUsers")
                            .child("Users")
                            .get()
                            .addOnSuccessListener(userSnap -> {
                                List<ForwardTarget> targets = new ArrayList<>();
                                List<String> names = new ArrayList<>();
                                for (DataSnapshot child : userSnap.getChildren()) {
                                    Users u = child.getValue(Users.class);
                                    if (u != null && u.getUid() != null && friendIds.contains(u.getUid())) {
                                        String displayName = u.getUserName() != null
                                                ? u.getUserName()
                                                : u.getPhoneNumber();
                                        targets.add(new ForwardTarget(
                                                Utils.getChatRoomId(myUid, u.getUid()), u, displayName));
                                        names.add(displayName);
                                    }
                                }

                                db.getReference("ChatRoom")
                                        .get()
                                        .addOnSuccessListener(roomSnap -> {
                                            for (DataSnapshot child : roomSnap.getChildren()) {
                                                ChatRoomModel room = child.getValue(ChatRoomModel.class);
                                                if (room != null && room.isGroup()
                                                        && room.getUserIds() != null
                                                        && room.getUserIds().contains(myUid)) {
                                                    String roomId = room.getChatRoomId() != null && !room.getChatRoomId().isEmpty()
                                                            ? room.getChatRoomId()
                                                            : child.getKey();
                                                    if (roomId == null || roomId.isEmpty()) continue;
                                                    String groupName = room.getGroupName() != null && !room.getGroupName().isEmpty()
                                                            ? room.getGroupName()
                                                            : getString(R.string.group_chat_default);
                                                    String label = getString(R.string.forward_group_label, groupName);
                                                    targets.add(new ForwardTarget(roomId, null, label));
                                                    names.add(label);
                                                }
                                            }

                                            if (targets.isEmpty()) {
                                                Toast.makeText(this, getString(R.string.forward_no_targets), Toast.LENGTH_SHORT).show();
                                                return;
                                            }
                                            new AlertDialog.Builder(this)
                                                    .setTitle(getString(R.string.forward_to_title))
                                                    .setItems(names.toArray(new String[0]), (d, which) ->
                                                            forwardMessageToTarget(msg, targets.get(which)))
                                                    .show();
                                        });
                            });
                });
    }

    private void forwardMessageToTarget(MessageModel msg, ForwardTarget target) {
        String myUid = Utils.getUserId();
        DatabaseReference targetRoomRef = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(target.roomId);

        long now = System.currentTimeMillis();
        targetRoomRef.get().addOnSuccessListener(snapshot -> {
            if (!snapshot.exists() && target.user != null) {
                ArrayList<String> ids = new ArrayList<>();
                ids.add(myUid);
                ids.add(target.user.getUid());
                ChatRoomModel room = new ChatRoomModel(target.roomId, ids, now, myUid);
                targetRoomRef.setValue(room);
            }
            String preview = getMessagePreviewText(msg);
            targetRoomRef.child("lastMessageTimeStamp").setValue(now);
            targetRoomRef.child("lastMessageSenderId").setValue(myUid);
            targetRoomRef.child("lastMessage").setValue(preview);

            MessageModel copy = new MessageModel(
                    msg.getMessage(), myUid, currentUserName,
                    msg.getMessageType(), msg.getMediaUrl(), msg.getFileName(), msg.getFileSize(), now);
            targetRoomRef.child("messages").push().setValue(copy);
            Toast.makeText(this, getString(R.string.forwarded_success), Toast.LENGTH_SHORT).show();
        });
    }

    private String getMessagePreviewText(MessageModel msg) {
        String type = msg.getMessageType() != null ? msg.getMessageType() : MessageModel.TYPE_TEXT;
        if (MessageModel.TYPE_IMAGE.equals(type)) return "[Image]";
        if (MessageModel.TYPE_VIDEO.equals(type)) return "[Video]";
        if (MessageModel.TYPE_AUDIO.equals(type)) return "[Audio]";
        if (MessageModel.TYPE_FILE.equals(type)) return "[File] " + msg.getFileName();
        return msg.getMessage();
    }

    private void showAttachmentPicker() {
        String[] options = {
                getString(R.string.media_image),
                getString(R.string.media_video),
                getString(R.string.media_audio),
                getString(R.string.media_document)
        };

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.attach_title))
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        pendingMediaType = MessageModel.TYPE_IMAGE;
                        filePickerLauncher.launch(new String[]{"image/*"});
                    } else if (which == 1) {
                        pendingMediaType = MessageModel.TYPE_VIDEO;
                        filePickerLauncher.launch(new String[]{"video/*"});
                    } else if (which == 2) {
                        pendingMediaType = MessageModel.TYPE_AUDIO;
                        filePickerLauncher.launch(new String[]{"audio/*"});
                    } else {
                        pendingMediaType = MessageModel.TYPE_FILE;
                        filePickerLauncher.launch(new String[]{"*/*"});
                    }
                })
                .show();
    }

    private void handleSelectedFile(Uri uri) {
        SupabaseStorageHelper.FileMetadata meta = SupabaseStorageHelper.getFileMetadata(this, uri);
        if (meta.fileSize > SupabaseStorageHelper.MAX_FILE_SIZE_BYTES) {
            Toast.makeText(this, getString(R.string.file_too_large), Toast.LENGTH_LONG).show();
            return;
        }

        String mediaType = resolveMediaType(meta.mimeType, pendingMediaType);
        binding.pbUpload.setVisibility(View.VISIBLE);
        binding.attachBtn.setEnabled(false);

        String storagePath = "chat_media/" + chatRoomId + "/" + System.currentTimeMillis() + "_" + meta.fileName;
        SupabaseStorageHelper.uploadFile(this, uri, storagePath, new SupabaseStorageHelper.UploadCallback() {
            @Override
            public void onSuccess(String publicUrl) {
                binding.pbUpload.setVisibility(View.GONE);
                binding.attachBtn.setEnabled(true);
                sendMediaMessage(mediaType, publicUrl, meta.fileName, meta.fileSize);
            }

            @Override
            public void onError(String errorMessage) {
                binding.pbUpload.setVisibility(View.GONE);
                binding.attachBtn.setEnabled(true);
                String msg = "FILE_TOO_LARGE".equals(errorMessage)
                        ? getString(R.string.file_too_large)
                        : getString(R.string.upload_failed, errorMessage);
                Toast.makeText(ChatActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String resolveMediaType(String mimeType, String fallback) {
        if (mimeType != null) {
            if (mimeType.startsWith("image/")) return MessageModel.TYPE_IMAGE;
            if (mimeType.startsWith("video/")) return MessageModel.TYPE_VIDEO;
            if (mimeType.startsWith("audio/")) return MessageModel.TYPE_AUDIO;
        }
        return fallback;
    }

    private void loadCurrentUserName() {
        String uid = Utils.getUserId();
        if (uid.isEmpty()) return;
        FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users")
                .child(uid)
                .child("userName")
                .get()
                .addOnSuccessListener(snapshot -> {
                    String name = snapshot.getValue(String.class);
                    if (name != null) {
                        currentUserName = name;
                    }
                });
    }

    private void sendTextMessage(String message) {
        DatabaseReference chatRoomRef = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId);

        long now = System.currentTimeMillis();
        chatRoomRef.child("lastMessageTimeStamp").setValue(now);
        chatRoomRef.child("lastMessageSenderId").setValue(Utils.getUserId());
        chatRoomRef.child("lastMessage").setValue(message);

        MessageModel messageModel = new MessageModel(message, Utils.getUserId(), currentUserName, now);
        attachReplyFields(messageModel);
        chatRoomRef.child("messages").push().setValue(messageModel);

        binding.etMessage.setText("");
        setTypingStatus(false);
        clearReply();
    }

    private void sendMediaMessage(String mediaType, String mediaUrl, String fileName, long fileSize) {
        DatabaseReference chatRoomRef = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId);

        String preview;
        if (MessageModel.TYPE_IMAGE.equals(mediaType)) {
            preview = "[Image]";
        } else if (MessageModel.TYPE_VIDEO.equals(mediaType)) {
            preview = "[Video]";
        } else if (MessageModel.TYPE_AUDIO.equals(mediaType)) {
            preview = "[Audio]";
        } else {
            preview = "[File] " + fileName;
        }

        long now = System.currentTimeMillis();
        chatRoomRef.child("lastMessageTimeStamp").setValue(now);
        chatRoomRef.child("lastMessageSenderId").setValue(Utils.getUserId());
        chatRoomRef.child("lastMessage").setValue(preview);

        MessageModel messageModel = new MessageModel(
                preview, Utils.getUserId(), currentUserName,
                mediaType, mediaUrl, fileName, fileSize, now);
        attachReplyFields(messageModel);
        chatRoomRef.child("messages").push().setValue(messageModel);
        clearReply();
    }

    private void attachReplyFields(MessageModel model) {
        if (replyingToMessage != null) {
            model.setReplyToId(replyingToMessage.getMessageId());
            model.setReplyToSender(replyingToMessage.getSenderName());
            model.setReplyToText(getMessagePreviewText(replyingToMessage));
        }
    }

    private void setupToolbar() {
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_search_chat) {
                boolean visible = binding.searchBarLayout.getVisibility() == View.VISIBLE;
                binding.searchBarLayout.setVisibility(visible ? View.GONE : View.VISIBLE);
                return true;
            }
            return false;
        });

        if (isGroup) {
            String groupName = getIntent().getStringExtra("groupName");
            binding.toolbar.setTitle(groupName != null && !groupName.isEmpty()
                    ? groupName
                    : getString(R.string.group_chat_default));
            binding.toolbar.setOnClickListener(v -> {
                if (!chatRoomId.isEmpty()) {
                    Intent intent = new Intent(this, GroupInfoActivity.class);
                    intent.putExtra("chatRoomId", chatRoomId);
                    groupInfoLauncher.launch(intent);
                }
            });
        } else {
            String otherUser = getIntent().getStringExtra("userName");
            if (otherUser != null) {
                binding.toolbar.setTitle(otherUser);
            }
            binding.toolbar.setOnClickListener(v -> {
                if (!user2Id.isEmpty()) {
                    Intent intent = new Intent(this, UserProfileActivity.class);
                    intent.putExtra("userId", user2Id);
                    startActivity(intent);
                }
            });
        }
    }

    private void createGetChatRoom() {
        if (isGroup) {
            String roomId = getIntent().getStringExtra("chatRoomId");
            chatRoomId = roomId != null ? roomId : "";
            return;
        }

        String id = getIntent().getStringExtra("userId");
        user2Id = id != null ? id : "";
        chatRoomId = Utils.getChatRoomId(Utils.getUserId(), user2Id);

        FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .child(chatRoomId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        ArrayList<String> userIds = new ArrayList<>();
                        userIds.add(Utils.getUserId());
                        userIds.add(user2Id);
                        ChatRoomModel chatRoom = new ChatRoomModel(chatRoomId, userIds, System.currentTimeMillis(), "");

                        FirebaseDatabase.getInstance()
                                .getReference("ChatRoom")
                                .child(chatRoomId)
                                .setValue(chatRoom);
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        setTypingStatus(false);
        typingHandler.removeCallbacksAndMessages(null);
        if (messagesQuery != null && messagesListener != null) {
            messagesQuery.removeEventListener(messagesListener);
        }
        if (roomRef != null && roomListener != null) {
            roomRef.removeEventListener(roomListener);
        }
        if (otherUserRef != null && otherUserListener != null) {
            otherUserRef.removeEventListener(otherUserListener);
        }
        if (typingRef != null && typingListener != null) {
            typingRef.removeEventListener(typingListener);
        }
        if (friendCheckRef != null && friendCheckListener != null) {
            friendCheckRef.removeEventListener(friendCheckListener);
        }
    }
}
