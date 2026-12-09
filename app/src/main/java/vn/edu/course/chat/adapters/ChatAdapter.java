package vn.edu.course.chat.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vn.edu.course.chat.ImageLoader;
import vn.edu.course.chat.R;
import vn.edu.course.chat.SupabaseStorageHelper;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.models.MessageModel;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    public interface OnMessageActionListener {
        void onMessageLongClick(MessageModel message);
    }

    private final List<MessageModel> messages = new ArrayList<>();
    private final boolean isGroup;
    private final OnMessageActionListener actionListener;

    public ChatAdapter(boolean isGroup, OnMessageActionListener actionListener) {
        this.isGroup = isGroup;
        this.actionListener = actionListener;
    }

    public void submitList(List<MessageModel> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    public int findPositionById(String messageId) {
        if (messageId == null || messageId.isEmpty()) return -1;
        for (int i = 0; i < messages.size(); i++) {
            if (messageId.equals(messages.get(i).getMessageId())) {
                return i;
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.message_row, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        MessageModel model = messages.get(position);
        String myUid = Utils.getUserId();
        boolean isMe = model.getSenderId() != null && model.getSenderId().equals(myUid);

        if (isMe) {
            holder.leftHolder.setVisibility(View.GONE);
            holder.leftReactions.setVisibility(View.GONE);
            holder.rightHolder.setVisibility(View.VISIBLE);
            bindBubble(
                    holder.rightHolder, holder.rightReply, holder.rightMessage,
                    holder.rightImage, holder.rightMediaInfo, holder.rightMeta,
                    holder.rightReactions, model, true, false
            );
        } else {
            holder.rightHolder.setVisibility(View.GONE);
            holder.rightReactions.setVisibility(View.GONE);
            holder.leftHolder.setVisibility(View.VISIBLE);
            bindBubble(
                    holder.leftHolder, holder.leftReply, holder.leftMessage,
                    holder.leftImage, holder.leftMediaInfo, holder.leftMeta,
                    holder.leftReactions, model, false, isGroup
            );
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    private void bindBubble(CardView holderCard, TextView replyView, TextView textView,
                            ImageView imageView, TextView mediaInfoView, TextView metaView,
                            TextView reactionsView, MessageModel model,
                            boolean isMe, boolean showSenderName) {
        Context context = holderCard.getContext();

        imageView.setVisibility(View.GONE);
        mediaInfoView.setVisibility(View.GONE);
        replyView.setVisibility(View.GONE);
        metaView.setVisibility(View.GONE);
        reactionsView.setVisibility(View.GONE);
        imageView.setOnClickListener(null);
        mediaInfoView.setOnClickListener(null);

        if (model.isRecalled()) {
            textView.setVisibility(View.VISIBLE);
            textView.setTypeface(null, Typeface.ITALIC);
            textView.setText(context.getString(R.string.message_recalled));
            holderCard.setOnLongClickListener(v -> {
                if (actionListener != null) actionListener.onMessageLongClick(model);
                return true;
            });
            return;
        }

        textView.setTypeface(null, Typeface.NORMAL);

        if (model.getReplyToText() != null && !model.getReplyToText().isEmpty()) {
            replyView.setVisibility(View.VISIBLE);
            String replyAuthor = model.getReplyToSender() != null && !model.getReplyToSender().isEmpty()
                    ? model.getReplyToSender()
                    : "";
            replyView.setText(replyAuthor.isEmpty()
                    ? model.getReplyToText()
                    : replyAuthor + ": " + model.getReplyToText());
        }

        String type = model.getMessageType() != null ? model.getMessageType() : MessageModel.TYPE_TEXT;
        String senderPrefix = (showSenderName && model.getSenderName() != null && !model.getSenderName().isEmpty())
                ? model.getSenderName() + ": "
                : "";

        if (MessageModel.TYPE_IMAGE.equals(type)) {
            if (!senderPrefix.isEmpty()) {
                textView.setVisibility(View.VISIBLE);
                textView.setText(senderPrefix.trim());
            } else {
                textView.setVisibility(View.GONE);
            }
            imageView.setVisibility(View.VISIBLE);
            ImageLoader.load(imageView, model.getMediaUrl(), R.drawable.ic_chat);
            imageView.setOnClickListener(v -> openMediaUrl(context, model.getMediaUrl()));
        } else if (MessageModel.TYPE_VIDEO.equals(type)
                || MessageModel.TYPE_AUDIO.equals(type)
                || MessageModel.TYPE_FILE.equals(type)) {
            if (!senderPrefix.isEmpty()) {
                textView.setVisibility(View.VISIBLE);
                textView.setText(senderPrefix.trim());
            } else {
                textView.setVisibility(View.GONE);
            }
            mediaInfoView.setVisibility(View.VISIBLE);
            String labelPrefix = getMediaPrefix(type);
            String name = model.getFileName() != null && !model.getFileName().isEmpty()
                    ? model.getFileName()
                    : type;
            String sizeStr = SupabaseStorageHelper.formatFileSize(model.getFileSize());
            String label = sizeStr.isEmpty()
                    ? labelPrefix + " " + name
                    : labelPrefix + " " + name + " (" + sizeStr + ")";
            mediaInfoView.setText(label);
            mediaInfoView.setOnClickListener(v -> openMediaUrl(context, model.getMediaUrl()));
        } else {
            textView.setVisibility(View.VISIBLE);
            textView.setText(senderPrefix + model.getMessage());
        }

        // Meta: edited + message status (sent / delivered / seen)
        StringBuilder metaBuilder = new StringBuilder();
        if (model.isEdited()) {
            metaBuilder.append(context.getString(R.string.edited_tag));
        }
        if (isMe) {
            if (metaBuilder.length() > 0) metaBuilder.append(" · ");
            metaBuilder.append(formatReadStatus(context, model));
        }
        if (metaBuilder.length() > 0) {
            metaView.setVisibility(View.VISIBLE);
            metaView.setText(metaBuilder.toString());
        }

        // Reactions summary
        String reactionText = formatReactions(model.getReactions());
        if (!reactionText.isEmpty()) {
            reactionsView.setVisibility(View.VISIBLE);
            reactionsView.setText(reactionText);
        }

        holderCard.setOnLongClickListener(v -> {
            if (actionListener != null) {
                actionListener.onMessageLongClick(model);
            }
            return true;
        });
    }

    private String formatReadStatus(Context context, MessageModel model) {
        String myUid = Utils.getUserId();
        int readCount = 0;
        if (model.getReadBy() != null) {
            for (Map.Entry<String, Boolean> entry : model.getReadBy().entrySet()) {
                if (Boolean.TRUE.equals(entry.getValue()) && !myUid.equals(entry.getKey())) {
                    readCount++;
                }
            }
        }
        if (readCount > 0) {
            if (isGroup) {
                return context.getString(R.string.status_seen_group, readCount);
            }
            return context.getString(R.string.status_seen);
        }
        if (MessageModel.STATUS_DELIVERED.equals(model.getStatus())) {
            return context.getString(R.string.status_delivered);
        }
        return context.getString(R.string.status_sent);
    }

    private String formatReactions(Map<String, String> reactions) {
        if (reactions == null || reactions.isEmpty()) return "";
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String emoji : reactions.values()) {
            if (emoji == null || emoji.isEmpty()) continue;
            Integer cur = counts.get(emoji);
            counts.put(emoji, cur == null ? 1 : cur + 1);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (sb.length() > 0) sb.append("  ");
            sb.append(e.getKey()).append(" ").append(e.getValue());
        }
        return sb.toString();
    }

    private String getMediaPrefix(String type) {
        if (MessageModel.TYPE_VIDEO.equals(type)) return "[Video]";
        if (MessageModel.TYPE_AUDIO.equals(type)) return "[Audio]";
        return "[File]";
    }

    private void openMediaUrl(Context context, String url) {
        if (url == null || url.isEmpty()) return;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, context.getString(R.string.cannot_open_file), Toast.LENGTH_SHORT).show();
        }
    }

    public static class ChatViewHolder extends RecyclerView.ViewHolder {
        CardView leftHolder;
        CardView rightHolder;
        TextView leftReply;
        TextView rightReply;
        TextView leftMessage;
        TextView rightMessage;
        ImageView leftImage;
        ImageView rightImage;
        TextView leftMediaInfo;
        TextView rightMediaInfo;
        TextView leftMeta;
        TextView rightMeta;
        TextView leftReactions;
        TextView rightReactions;

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            leftHolder = itemView.findViewById(R.id.leftHolder);
            rightHolder = itemView.findViewById(R.id.rightHolder);
            leftReply = itemView.findViewById(R.id.leftReply);
            rightReply = itemView.findViewById(R.id.rightReply);
            leftMessage = itemView.findViewById(R.id.leftChat);
            rightMessage = itemView.findViewById(R.id.rightChat);
            leftImage = itemView.findViewById(R.id.leftImage);
            rightImage = itemView.findViewById(R.id.rightImage);
            leftMediaInfo = itemView.findViewById(R.id.leftMediaInfo);
            rightMediaInfo = itemView.findViewById(R.id.rightMediaInfo);
            leftMeta = itemView.findViewById(R.id.leftMeta);
            rightMeta = itemView.findViewById(R.id.rightMeta);
            leftReactions = itemView.findViewById(R.id.leftReactions);
            rightReactions = itemView.findViewById(R.id.rightReactions);
        }
    }
}
