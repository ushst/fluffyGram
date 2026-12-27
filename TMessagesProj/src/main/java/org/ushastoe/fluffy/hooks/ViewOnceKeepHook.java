package org.ushastoe.fluffy.hooks;

import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.ushastoe.fluffy.patches.ViewOnceKeepPatch;

import java.io.File;
import java.util.ArrayList;

public final class ViewOnceKeepHook {
    private ViewOnceKeepHook() {
    }

    public static boolean isEnabled() {
        return ViewOnceKeepPatch.isEnabled();
    }

    public static void setEnabled(boolean enabled) {
        ViewOnceKeepPatch.setEnabled(enabled);
    }

    public static boolean wantsKeep(MessageObject messageObject) {
        return ViewOnceKeepPatch.wantsKeep(messageObject);
    }

    public static boolean capture(MessageObject messageObject) {
        return ViewOnceKeepPatch.capture(messageObject);
    }

    public static void reveal(MessageObject messageObject) {
        ViewOnceKeepPatch.reveal(messageObject);
    }

    public static void restore(MessageObject messageObject) {
        ViewOnceKeepPatch.restore(messageObject);
    }

    public static void restoreStored(int account, ArrayList<TLRPC.Message> messages) {
        ViewOnceKeepPatch.restoreStored(account, messages);
    }

    public static boolean protectFromWipe(int account, TLRPC.Message message) {
        return ViewOnceKeepPatch.protectFromWipe(account, message);
    }

    public static boolean shouldSuppressMediaUpdate(int account, TLRPC.Message message) {
        return ViewOnceKeepPatch.shouldSuppressMediaUpdate(account, message);
    }

    public static boolean useLocalPhoto(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return false;
        }
        String path = messageObject.messageOwner.attachPath;
        if (path == null || !path.contains("fluffy_view_once") || !path.endsWith(".file")) {
            return false;
        }
        File file = new File(path);
        return file.exists() && file.length() > 0;
    }
}
