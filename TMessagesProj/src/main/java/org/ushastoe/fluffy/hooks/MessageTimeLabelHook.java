package org.ushastoe.fluffy.hooks;

import android.text.TextUtils;

import org.telegram.messenger.MessageObject;
import org.ushastoe.fluffy.patches.MessageTimeLabelPatch;

public final class MessageTimeLabelHook {
    private MessageTimeLabelHook() {
    }

    /** Fluffy replacement for the whole time label, or null to keep the Telegram one. */
    public static CharSequence buildOverrideTimeLabel(MessageObject messageObject, boolean edited) {
        if (messageObject.scheduled) {
            return ScheduledMessageIndicatorHook.buildScheduledTimeLabel(messageObject);
        }
        if (DeletedMessageIndicatorHook.isLocallyDeleted(messageObject)) {
            return DeletedMessageIndicatorHook.buildDeletedTimeLabel(messageObject);
        }
        final CharSequence custom = buildCustomTimeLabel(messageObject, edited);
        if (!TextUtils.isEmpty(custom)) {
            return custom;
        }
        if (messageObject.messageOwner != null && messageObject.messageOwner.silent) {
            return buildSilentTimeLabel(messageObject, edited);
        }
        return null;
    }

    public static CharSequence buildSilentTimeLabel(MessageObject messageObject, boolean edited) {
        return MessageTimeLabelPatch.buildSilentTimeLabel(messageObject, edited);
    }

    public static CharSequence buildCustomTimeLabel(MessageObject messageObject, boolean edited) {
        return MessageTimeLabelPatch.buildCustomTimeLabel(messageObject, edited);
    }

    public static int getTimeWidthAdjustment(MessageObject messageObject) {
        return MessageTimeLabelPatch.getTimeWidthAdjustment(messageObject);
    }
}
