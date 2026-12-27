package org.ushastoe.fluffy.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.ushastoe.fluffy.hooks.AppearanceSettingsHook;
import org.ushastoe.fluffy.smartreply.EmbeddingModelStore;
import org.ushastoe.fluffy.hooks.ChannelReadAndNextHook;
import org.ushastoe.fluffy.hooks.ChatVideoVolumeButtonsHook;
import org.ushastoe.fluffy.hooks.ChatFirstMessageHook;
import org.ushastoe.fluffy.hooks.CombineMessagesHook;
import org.ushastoe.fluffy.hooks.ForceCopyHook;
import org.ushastoe.fluffy.hooks.ForwardCommentOrderHook;
import org.ushastoe.fluffy.hooks.ForwardedOriginalReactionsHook;
import org.ushastoe.fluffy.hooks.InAppCameraSettingsHook;
import org.ushastoe.fluffy.hooks.QuickShareMediaHook;
import org.ushastoe.fluffy.hooks.TextUndoRedoHook;
import org.ushastoe.fluffy.hooks.UnlimitedPinsHook;
import org.ushastoe.fluffy.hooks.ViewOnceKeepHook;
import org.ushastoe.fluffy.patches.FluffySettingsDeepLinkPatch;
import org.ushastoe.fluffy.utils.FluffySettingsTargetAnimator;

import java.util.ArrayList;

public class FluffyGeneralActivity extends BaseFragment {

    private static final String ARG_TARGET = "fluffy_general_target";

    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_CHECK = 1;
    private static final int VIEW_TYPE_INFO = 2;
    private static final int VIEW_TYPE_ACTION = 3;

    private static final int ROW_GENERAL_HEADER = 0;
    private static final int ROW_IN_APP_CAMERA = 1;
    private static final int ROW_IN_APP_CAMERA_INFO = 2;
    private static final int ROW_CHAT_VIDEO_VOLUME_BUTTONS = 3;
    private static final int ROW_CHAT_VIDEO_VOLUME_BUTTONS_INFO = 4;
    private static final int ROW_CHAT_FIRST_MESSAGE = 5;
    private static final int ROW_CHAT_FIRST_MESSAGE_INFO = 6;
    private static final int ROW_COMBINE_MESSAGES = 7;
    private static final int ROW_COMBINE_MESSAGES_INFO = 8;
    private static final int ROW_FORCE_COPY = 9;
    private static final int ROW_FORCE_COPY_INFO = 10;
    private static final int ROW_TEXT_UNDO_REDO = 11;
    private static final int ROW_TEXT_UNDO_REDO_INFO = 12;
    private static final int ROW_FORWARD_COMMENT_ORDER = 13;
    private static final int ROW_FORWARD_COMMENT_ORDER_INFO = 14;
    private static final int ROW_FORWARDED_ORIGINAL_REACTIONS = 19;
    private static final int ROW_FORWARDED_ORIGINAL_REACTIONS_INFO = 20;
    private static final int ROW_QUICK_SHARE_MEDIA = 15;
    private static final int ROW_QUICK_SHARE_MEDIA_INFO = 16;
    private static final int ROW_UNLIMITED_PINS = 17;
    private static final int ROW_UNLIMITED_PINS_INFO = 18;
    private static final int ROW_SMART_REPLY = 21;
    private static final int ROW_SMART_REPLY_INFO = 22;
    private static final int ROW_SMART_REPLY_HISTORY = 23;
    private static final int ROW_SMART_REPLY_HISTORY_INFO = 24;
    private static final int ROW_SMART_REPLY_SEMANTIC = 25;
    private static final int ROW_SMART_REPLY_SEMANTIC_INFO = 26;

    private static final int ROW_SMART_REPLY_HISTORY_VIEW = 27;
    private static final int ROW_CHANNEL_READ_AND_NEXT = 28;
    private static final int ROW_CHANNEL_READ_AND_NEXT_INFO = 29;
    private static final int ROW_KEEP_VIEW_ONCE = 30;
    private static final int ROW_KEEP_VIEW_ONCE_INFO = 31;

    private RecyclerListView listView;
    private ListAdapter adapter;
    private final ArrayList<ItemInner> items = new ArrayList<>();

    public FluffyGeneralActivity() {
        super();
    }

    public FluffyGeneralActivity(Bundle args) {
        super(args);
    }

    public static FluffyGeneralActivity createForTarget(String target) {
        Bundle args = new Bundle();
        args.putString(ARG_TARGET, target);
        return new FluffyGeneralActivity(args);
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString(R.string.FluffyGeneral));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new RecyclerListView(context);
        listView.setSections();
        actionBar.setAdaptiveBackground(listView);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        listView.setAdapter(adapter = new ListAdapter());
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= items.size()) {
                return;
            }
            ItemInner item = items.get(position);
            if (item.id == ROW_SMART_REPLY_HISTORY_VIEW) {
                presentFragment(new SmartReplyHistoryActivity());
            } else if (item.id == ROW_IN_APP_CAMERA) {
                boolean enabled = !InAppCameraSettingsHook.isEnabled();
                InAppCameraSettingsHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_CHAT_VIDEO_VOLUME_BUTTONS) {
                boolean enabled = !ChatVideoVolumeButtonsHook.isEnabled();
                ChatVideoVolumeButtonsHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_CHAT_FIRST_MESSAGE) {
                boolean enabled = !ChatFirstMessageHook.isEnabled();
                ChatFirstMessageHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_CHANNEL_READ_AND_NEXT) {
                boolean enabled = !ChannelReadAndNextHook.isEnabled();
                ChannelReadAndNextHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_COMBINE_MESSAGES) {
                boolean enabled = !CombineMessagesHook.isEnabled();
                CombineMessagesHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_FORCE_COPY) {
                boolean enabled = !ForceCopyHook.isEnabled();
                ForceCopyHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_TEXT_UNDO_REDO) {
                boolean enabled = !TextUndoRedoHook.isEnabled();
                TextUndoRedoHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_FORWARD_COMMENT_ORDER) {
                boolean enabled = !ForwardCommentOrderHook.isEnabled();
                ForwardCommentOrderHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_FORWARDED_ORIGINAL_REACTIONS) {
                boolean enabled = !ForwardedOriginalReactionsHook.isEnabled();
                ForwardedOriginalReactionsHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_QUICK_SHARE_MEDIA) {
                boolean enabled = !QuickShareMediaHook.isEnabled();
                QuickShareMediaHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_KEEP_VIEW_ONCE) {
                boolean enabled = !ViewOnceKeepHook.isEnabled();
                ViewOnceKeepHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_UNLIMITED_PINS) {
                boolean enabled = !UnlimitedPinsHook.isEnabled();
                UnlimitedPinsHook.setEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_SMART_REPLY) {
                boolean enabled = !AppearanceSettingsHook.isSmartReplyEnabled();
                AppearanceSettingsHook.setSmartReplyEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            } else if (item.id == ROW_SMART_REPLY_SEMANTIC) {
                boolean enabled = !AppearanceSettingsHook.isSmartReplySemanticEnabled();
                AppearanceSettingsHook.setSmartReplySemanticEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
                updateItems();
            } else if (item.id == ROW_SMART_REPLY_HISTORY) {
                boolean enabled = !AppearanceSettingsHook.isSmartReplyHistoryEnabled();
                AppearanceSettingsHook.setSmartReplyHistoryEnabled(enabled);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
            }
        });
        listView.setOnItemLongClickListener((view, position) -> copyDeepLinkForPosition(position));
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        updateItems();
        applyTargetScroll();

        fragmentView = frameLayout;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        EmbeddingModelStore.setListener(this::updateItems);
        updateItems();
        applyTargetScroll();
    }

    @Override
    public void onPause() {
        super.onPause();
        EmbeddingModelStore.setListener(null);
    }

    private void updateItems() {
        items.clear();
        items.add(new ItemInner(VIEW_TYPE_HEADER, ROW_GENERAL_HEADER, LocaleController.getString(R.string.FluffyGeneralSection), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_IN_APP_CAMERA, LocaleController.getString(R.string.FluffyInAppCamera), InAppCameraSettingsHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_IN_APP_CAMERA_INFO, LocaleController.getString(R.string.FluffyInAppCameraInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_CHAT_VIDEO_VOLUME_BUTTONS, LocaleController.getString(R.string.FluffyChatVideoVolumeButtons), ChatVideoVolumeButtonsHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_CHAT_VIDEO_VOLUME_BUTTONS_INFO, LocaleController.getString(R.string.FluffyChatVideoVolumeButtonsInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_CHAT_FIRST_MESSAGE, LocaleController.getString(R.string.FluffyGoToFirstMessage), ChatFirstMessageHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_CHAT_FIRST_MESSAGE_INFO, LocaleController.getString(R.string.FluffyGoToFirstMessageInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_CHANNEL_READ_AND_NEXT, LocaleController.getString(R.string.FluffyReadAndNextChannelButton), ChannelReadAndNextHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_CHANNEL_READ_AND_NEXT_INFO, LocaleController.getString(R.string.FluffyReadAndNextChannelButtonInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_COMBINE_MESSAGES, LocaleController.getString(R.string.FluffyCombineMessages), CombineMessagesHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_COMBINE_MESSAGES_INFO, LocaleController.getString(R.string.FluffyCombineMessagesInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_FORCE_COPY, LocaleController.getString(R.string.FluffyForceCopy), ForceCopyHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_FORCE_COPY_INFO, LocaleController.getString(R.string.FluffyForceCopyInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_TEXT_UNDO_REDO, LocaleController.getString(R.string.FluffyTextUndoRedo), TextUndoRedoHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_TEXT_UNDO_REDO_INFO, LocaleController.getString(R.string.FluffyTextUndoRedoInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_FORWARD_COMMENT_ORDER, LocaleController.getString(R.string.FluffySendCommentAfterForward), ForwardCommentOrderHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_FORWARD_COMMENT_ORDER_INFO, LocaleController.getString(R.string.FluffySendCommentAfterForwardInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_FORWARDED_ORIGINAL_REACTIONS, LocaleController.getString(R.string.FluffyForwardedOriginalReactions), ForwardedOriginalReactionsHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_FORWARDED_ORIGINAL_REACTIONS_INFO, LocaleController.getString(R.string.FluffyForwardedOriginalReactionsInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_QUICK_SHARE_MEDIA, LocaleController.getString(R.string.FluffyQuickSharePrivateMedia), QuickShareMediaHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_QUICK_SHARE_MEDIA_INFO, LocaleController.getString(R.string.FluffyQuickSharePrivateMediaInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_KEEP_VIEW_ONCE, LocaleController.getString(R.string.FluffyKeepViewOnce), ViewOnceKeepHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_KEEP_VIEW_ONCE_INFO, LocaleController.getString(R.string.FluffyKeepViewOnceInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_UNLIMITED_PINS, LocaleController.getString(R.string.FluffyUnlimitedUnarchivedPins), UnlimitedPinsHook.isEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_UNLIMITED_PINS_INFO, LocaleController.getString(R.string.FluffyUnlimitedUnarchivedPinsInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_SMART_REPLY, LocaleController.getString(R.string.FluffySmartReply), AppearanceSettingsHook.isSmartReplyEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_SMART_REPLY_INFO, LocaleController.getString(R.string.FluffySmartReplyInfo), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_SMART_REPLY_HISTORY, LocaleController.getString(R.string.FluffySmartReplyHistory), AppearanceSettingsHook.isSmartReplyHistoryEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_SMART_REPLY_HISTORY_INFO, LocaleController.getString(R.string.FluffySmartReplyHistoryInfo), false));
        items.add(new ItemInner(VIEW_TYPE_ACTION, ROW_SMART_REPLY_HISTORY_VIEW, LocaleController.getString(R.string.FluffySmartReplyHistoryView), false));
        items.add(new ItemInner(VIEW_TYPE_CHECK, ROW_SMART_REPLY_SEMANTIC, LocaleController.getString(R.string.FluffySmartReplySemantic), AppearanceSettingsHook.isSmartReplySemanticEnabled()));
        items.add(new ItemInner(VIEW_TYPE_INFO, ROW_SMART_REPLY_SEMANTIC_INFO, semanticInfoText(), false));
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private static String semanticInfoText() {
        String info = LocaleController.formatString(R.string.FluffySmartReplySemanticInfo, EmbeddingModelStore.DOWNLOAD_MB);
        if (!AppearanceSettingsHook.isSmartReplySemanticEnabled()) {
            return info;
        }
        String status;
        switch (EmbeddingModelStore.getState()) {
            case DOWNLOADING:
                status = LocaleController.formatString(R.string.FluffySmartReplySemanticDownloading, EmbeddingModelStore.getProgressPercent());
                break;
            case READY:
                status = LocaleController.getString(R.string.FluffySmartReplySemanticReady);
                break;
            case FAILED:
                status = LocaleController.getString(R.string.FluffySmartReplySemanticFailed);
                break;
            default:
                return info;
        }
        return info + "\n\n" + status;
    }

    private boolean copyDeepLinkForPosition(int position) {
        if (position < 0 || position >= items.size()) {
            return false;
        }
        ItemInner item = items.get(position);
        String link;
        if (item.id == ROW_IN_APP_CAMERA || item.id == ROW_IN_APP_CAMERA_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "in-app-camera");
        } else if (item.id == ROW_CHAT_VIDEO_VOLUME_BUTTONS || item.id == ROW_CHAT_VIDEO_VOLUME_BUTTONS_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "chat-video-volume-buttons");
        } else if (item.id == ROW_CHAT_FIRST_MESSAGE || item.id == ROW_CHAT_FIRST_MESSAGE_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "go-to-first-message");
        } else if (item.id == ROW_CHANNEL_READ_AND_NEXT || item.id == ROW_CHANNEL_READ_AND_NEXT_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "channel-read-and-next");
        } else if (item.id == ROW_COMBINE_MESSAGES || item.id == ROW_COMBINE_MESSAGES_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "combine-messages");
        } else if (item.id == ROW_FORCE_COPY || item.id == ROW_FORCE_COPY_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "force-copy");
        } else if (item.id == ROW_TEXT_UNDO_REDO || item.id == ROW_TEXT_UNDO_REDO_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "text-undo-redo");
        } else if (item.id == ROW_FORWARD_COMMENT_ORDER || item.id == ROW_FORWARD_COMMENT_ORDER_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "send-comment-after-forward");
        } else if (item.id == ROW_FORWARDED_ORIGINAL_REACTIONS || item.id == ROW_FORWARDED_ORIGINAL_REACTIONS_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "forwarded-original-reactions");
        } else if (item.id == ROW_QUICK_SHARE_MEDIA || item.id == ROW_QUICK_SHARE_MEDIA_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "quick-share-private-media");
        } else if (item.id == ROW_KEEP_VIEW_ONCE || item.id == ROW_KEEP_VIEW_ONCE_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "keep-view-once");
        } else if (item.id == ROW_UNLIMITED_PINS || item.id == ROW_UNLIMITED_PINS_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "unlimited-unarchived-pins");
        } else if (item.id == ROW_SMART_REPLY || item.id == ROW_SMART_REPLY_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "smart-reply");
        } else if (item.id == ROW_SMART_REPLY_SEMANTIC || item.id == ROW_SMART_REPLY_SEMANTIC_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "smart-reply-semantic");
        } else if (item.id == ROW_SMART_REPLY_HISTORY || item.id == ROW_SMART_REPLY_HISTORY_INFO) {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general", "smart-reply-history");
        } else {
            link = FluffySettingsDeepLinkPatch.buildSettingsLink("general");
        }
        return FluffySettingsDeepLinkPatch.copyLink(this, link);
    }

    private void applyTargetScroll() {
        if (listView == null) {
            return;
        }
        int rowId = getTargetRowId();
        if (rowId < 0) {
            return;
        }
        int index = findItemIndexById(rowId);
        if (index < 0) {
            return;
        }
        listView.post(() -> {
            if (listView == null) {
                return;
            }
            FluffySettingsTargetAnimator.scrollAndPulseTarget(listView, index);
        });
    }

    private int getTargetRowId() {
        Bundle args = getArguments();
        if (args == null) {
            return -1;
        }
        String target = args.getString(ARG_TARGET);
        if (TextUtils.isEmpty(target)) {
            return -1;
        }
        if ("in-app-camera".equals(target)) {
            return ROW_IN_APP_CAMERA;
        }
        if ("chat-video-volume-buttons".equals(target)) {
            return ROW_CHAT_VIDEO_VOLUME_BUTTONS;
        }
        if ("go-to-first-message".equals(target)) {
            return ROW_CHAT_FIRST_MESSAGE;
        }
        if ("channel-read-and-next".equals(target)) {
            return ROW_CHANNEL_READ_AND_NEXT;
        }
        if ("combine-messages".equals(target)) {
            return ROW_COMBINE_MESSAGES;
        }
        if ("force-copy".equals(target)) {
            return ROW_FORCE_COPY;
        }
        if ("text-undo-redo".equals(target)) {
            return ROW_TEXT_UNDO_REDO;
        }
        if ("send-comment-after-forward".equals(target)) {
            return ROW_FORWARD_COMMENT_ORDER;
        }
        if ("forwarded-original-reactions".equals(target)) {
            return ROW_FORWARDED_ORIGINAL_REACTIONS;
        }
        if ("quick-share-private-media".equals(target)) {
            return ROW_QUICK_SHARE_MEDIA;
        }
        if ("keep-view-once".equals(target)) {
            return ROW_KEEP_VIEW_ONCE;
        }
        if ("unlimited-unarchived-pins".equals(target)) {
            return ROW_UNLIMITED_PINS;
        }
        if ("smart-reply".equals(target)) {
            return ROW_SMART_REPLY;
        }
        if ("smart-reply-semantic".equals(target)) {
            return ROW_SMART_REPLY_SEMANTIC;
        }
        if ("smart-reply-history".equals(target)) {
            return ROW_SMART_REPLY_HISTORY;
        }
        return -1;
    }

    private int findItemIndexById(int id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == id) {
                return i;
            }
        }
        return -1;
    }

    private static class ItemInner {
        final int viewType;
        final int id;
        final CharSequence text;
        final boolean checked;

        ItemInner(int viewType, int id, CharSequence text, boolean checked) {
            this.viewType = viewType;
            this.id = id;
            this.text = text;
            this.checked = checked;
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == VIEW_TYPE_CHECK || holder.getItemViewType() == VIEW_TYPE_ACTION;
        }

        @Override
        public int getItemViewType(int position) {
            return items.get(position).viewType;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == VIEW_TYPE_HEADER) {
                view = new HeaderCell(parent.getContext());
            } else if (viewType == VIEW_TYPE_ACTION) {
                view = new TextSettingsCell(parent.getContext());
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == VIEW_TYPE_CHECK) {
                view = new TextCheckCell(parent.getContext());
                view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else {
                view = new TextInfoPrivacyCell(parent.getContext());
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            ItemInner item = items.get(position);
            if (holder.getItemViewType() == VIEW_TYPE_HEADER) {
                ((HeaderCell) holder.itemView).setText(item.text);
            } else if (holder.getItemViewType() == VIEW_TYPE_ACTION) {
                ((TextSettingsCell) holder.itemView).setText(item.text.toString(), false);
            } else if (holder.getItemViewType() == VIEW_TYPE_CHECK) {
                ((TextCheckCell) holder.itemView).setTextAndCheck(item.text, item.checked, false);
            } else {
                ((TextInfoPrivacyCell) holder.itemView).setText(item.text);
            }
        }
    }
}
