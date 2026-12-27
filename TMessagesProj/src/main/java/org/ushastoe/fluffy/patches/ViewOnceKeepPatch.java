package org.ushastoe.fluffy.patches;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

// Keeps incoming view-once media on this device after it is opened.
// The read receipt is still sent, so the other side sees the message as read and gone.
public final class ViewOnceKeepPatch {
    private static final String PREFS_NAME = "fluffy_general_settings";
    private static final String KEY_ENABLED = "keep_view_once_media";
    private static final String DIR_NAME = "fluffy_view_once";
    private static final int VIEW_ONCE_TTL = 0x7FFFFFFF;
    private static final Object LOCK = new Object();

    private ViewOnceKeepPatch() {
    }

    public static String exportSettingsJson() {
        JSONObject object = new JSONObject();
        try {
            object.put(KEY_ENABLED, isEnabled());
        } catch (Exception ignore) {
        }
        return object.toString();
    }

    public static void importSettingsJson(String json) {
        try {
            JSONObject object = TextUtils.isEmpty(json) ? new JSONObject() : new JSONObject(json);
            setEnabled(object.optBoolean(KEY_ENABLED, true));
        } catch (Exception ignore) {
        }
    }

    public static boolean isEnabled() {
        SharedPreferences preferences = getPreferences();
        return preferences == null || preferences.getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(boolean enabled) {
        SharedPreferences preferences = getPreferences();
        if (preferences == null) {
            return;
        }
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static boolean wantsKeep(MessageObject messageObject) {
        return isEnabled() && isIncomingViewOnce(messageObject);
    }

    public static boolean capture(MessageObject messageObject) {
        if (!isIncomingViewOnce(messageObject)) {
            return false;
        }
        if (!isEnabled()) {
            return false;
        }
        TLRPC.Message message = messageObject.messageOwner;
        return saveBackup(messageObject.currentAccount, dialogId(message), message.id, message);
    }

    public static void reveal(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        if (!isEnabled() && !hasBackup(messageObject.currentAccount, messageObject.messageOwner)) {
            return;
        }
        capture(messageObject);
        if (!applyKeptState(messageObject.currentAccount, messageObject.messageOwner)) {
            return;
        }
        messageObject.forceExpired = false;
        messageObject.setType();
        messageObject.checkMediaExistance();
        NotificationCenter.getInstance(messageObject.currentAccount).postNotificationName(NotificationCenter.updateMessageMedia, messageObject.messageOwner);
    }

    public static void restore(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        TLRPC.Message message = messageObject.messageOwner;
        if (!shouldRestore(messageObject.currentAccount, message)) {
            return;
        }
        if (!applyKeptState(messageObject.currentAccount, message)) {
            return;
        }
        messageObject.forceExpired = false;
    }

    public static void restoreStored(int account, java.util.ArrayList<TLRPC.Message> messages) {
        if (messages == null || messages.isEmpty()) {
            return;
        }
        for (int i = 0; i < messages.size(); i++) {
            TLRPC.Message message = messages.get(i);
            if (shouldRestore(account, message)) {
                applyKeptState(account, message);
            }
        }
    }

    public static boolean protectFromWipe(int account, TLRPC.Message message) {
        if (message == null || message.out || message.id == 0) {
            return false;
        }
        boolean incomingViewOnce = isViewOnce(message);
        boolean alreadyKept = hasBackup(account, message);
        if (!alreadyKept && !(incomingViewOnce && isEnabled())) {
            return false;
        }
        if (!alreadyKept && !saveBackup(account, dialogId(message), message.id, message)) {
            return false;
        }
        return applyKeptState(account, message);
    }

    public static boolean shouldSuppressMediaUpdate(int account, TLRPC.Message message) {
        return message != null && hasBackup(account, message) && message.ttl == 0;
    }

    private static boolean shouldRestore(int account, TLRPC.Message message) {
        if (message == null || message.out || message.id == 0) {
            return false;
        }
        if (!isViewOnce(message) && !isWipedMedia(message) && !isKeptAttachPath(message.attachPath)) {
            return false;
        }
        return hasBackup(account, message);
    }

    private static boolean applyKeptState(int account, TLRPC.Message message) {
        synchronized (LOCK) {
            long dialogId = dialogId(message);
            File mediaFile = mediaFile(account, dialogId, message.id);
            File payloadFile = payloadFile(account, dialogId, message.id);
            if (!mediaFile.exists() || mediaFile.length() <= 0 || !payloadFile.exists()) {
                return false;
            }
            if (isWipedMedia(message) || isViewOnce(message) || message.media == null) {
                TLRPC.MessageMedia stored = readMedia(payloadFile);
                if (stored == null) {
                    return false;
                }
                message.media = stored;
            }
            if (message.media == null) {
                return false;
            }
            message.ttl = 0;
            message.media.ttl_seconds = 0;
            message.media.flags &= ~TLObject.FLAG_2;
            message.media_unread = false;
            message.attachPath = mediaFile.getAbsolutePath();
            copyToLoaderPath(account, message, mediaFile);
            return true;
        }
    }

    private static boolean saveBackup(int account, long dialogId, int messageId, TLRPC.Message message) {
        if (message == null || messageId == 0 || !hasRealMedia(message)) {
            return false;
        }
        synchronized (LOCK) {
            File payloadFile = payloadFile(account, dialogId, messageId);
            File mediaFile = mediaFile(account, dialogId, messageId);
            if (payloadFile.exists() && mediaFile.exists() && mediaFile.length() > 0) {
                return true;
            }
            File source = findSourceFile(account, message);
            if (source == null) {
                return false;
            }
            try {
                writeMedia(payloadFile, message.media);
                copyFile(source, mediaFile);
                return mediaFile.exists() && mediaFile.length() > 0;
            } catch (Exception e) {
                FileLog.e(e);
                payloadFile.delete();
                mediaFile.delete();
                return false;
            }
        }
    }

    private static void copyToLoaderPath(int account, TLRPC.Message message, File source) {
        try {
            File dest = FileLoader.getInstance(account).getPathToMessage(message, false);
            if (dest == null || dest.getName().length() == 0) {
                return;
            }
            copyFile(source, dest);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static File findSourceFile(int account, TLRPC.Message message) {
        if (!TextUtils.isEmpty(message.attachPath)) {
            File attached = new File(message.attachPath);
            if (attached.exists() && attached.length() > 0) {
                return attached;
            }
        }
        File cached = FileLoader.getInstance(account).getPathToMessage(message, false);
        if (cached != null && cached.exists() && cached.length() > 0) {
            return cached;
        }
        File forcedCache = FileLoader.getInstance(account).getPathToMessage(message, true, false);
        if (forcedCache != null && forcedCache.exists() && forcedCache.length() > 0) {
            return forcedCache;
        }
        return null;
    }

    private static boolean isIncomingViewOnce(MessageObject messageObject) {
        return messageObject != null
                && messageObject.messageOwner != null
                && !messageObject.messageOwner.out
                && messageObject.getId() != 0
                && isViewOnce(messageObject.messageOwner);
    }

    private static boolean isViewOnce(TLRPC.Message message) {
        if (message == null) {
            return false;
        }
        if (message.ttl == VIEW_ONCE_TTL) {
            return true;
        }
        TLRPC.MessageMedia media = MessageObject.getMedia(message);
        return media != null && media.ttl_seconds == VIEW_ONCE_TTL;
    }

    private static boolean isWipedMedia(TLRPC.Message message) {
        TLRPC.MessageMedia media = MessageObject.getMedia(message);
        if (media != null && (media.photo instanceof TLRPC.TL_photoEmpty || media.document instanceof TLRPC.TL_documentEmpty)) {
            return true;
        }
        return (media == null || media instanceof TLRPC.TL_messageMediaEmpty) && message.ttl == VIEW_ONCE_TTL;
    }

    private static boolean hasRealMedia(TLRPC.Message message) {
        TLRPC.MessageMedia media = MessageObject.getMedia(message);
        if (media == null || media instanceof TLRPC.TL_messageMediaEmpty) {
            return false;
        }
        if (media.photo instanceof TLRPC.TL_photoEmpty || media.document instanceof TLRPC.TL_documentEmpty) {
            return false;
        }
        if (media.photo instanceof TLRPC.TL_photo) {
            return media.photo.sizes != null && !media.photo.sizes.isEmpty();
        }
        return media.document instanceof TLRPC.TL_document;
    }

    private static boolean hasBackup(int account, TLRPC.Message message) {
        if (message == null || message.id == 0) {
            return false;
        }
        File mediaFile = mediaFile(account, dialogId(message), message.id);
        File payloadFile = payloadFile(account, dialogId(message), message.id);
        return mediaFile.exists() && mediaFile.length() > 0 && payloadFile.exists();
    }

    private static boolean isKeptAttachPath(String path) {
        return path != null && path.contains(DIR_NAME);
    }

    private static long dialogId(TLRPC.Message message) {
        if (message.dialog_id != 0) {
            return message.dialog_id;
        }
        return MessageObject.getDialogId(message);
    }

    private static void writeMedia(File file, TLRPC.MessageMedia media) throws Exception {
        SerializedData data = new SerializedData(media.getObjectSize());
        media.serializeToStream(data);
        byte[] bytes = data.toByteArray();
        data.cleanup();
        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (FileOutputStream outputStream = new FileOutputStream(file)) {
            outputStream.write(bytes);
        }
    }

    private static TLRPC.MessageMedia readMedia(File file) {
        try {
            byte[] bytes = readBytes(file);
            if (bytes == null || bytes.length == 0) {
                return null;
            }
            SerializedData data = new SerializedData(bytes);
            int constructor = data.readInt32(false);
            TLRPC.MessageMedia media = TLRPC.MessageMedia.TLdeserialize(data, constructor, false);
            data.cleanup();
            return media;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private static byte[] readBytes(File file) throws Exception {
        try (FileInputStream inputStream = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) file.length()];
            int offset = 0;
            while (offset < bytes.length) {
                int read = inputStream.read(bytes, offset, bytes.length - offset);
                if (read < 0) {
                    break;
                }
                offset += read;
            }
            return bytes;
        }
    }

    private static void copyFile(File source, File dest) throws Exception {
        if (source == null || dest == null) {
            return;
        }
        if (source.getAbsolutePath().equals(dest.getAbsolutePath())) {
            return;
        }
        if (dest.exists() && dest.length() == source.length() && dest.length() > 0) {
            return;
        }
        File parent = dest.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        File temporary = new File(dest.getAbsolutePath() + ".tmp");
        try (FileInputStream inputStream = new FileInputStream(source);
             FileOutputStream outputStream = new FileOutputStream(temporary)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = inputStream.read(buffer)) >= 0) {
                outputStream.write(buffer, 0, read);
            }
            outputStream.getFD().sync();
        }
        if (dest.exists() && !dest.delete()) {
            temporary.delete();
            return;
        }
        if (!temporary.renameTo(dest)) {
            temporary.delete();
        }
    }

    private static File mediaFile(int account, long dialogId, int messageId) {
        return new File(directory(), account + "_d" + dialogId + "_m" + messageId + ".file");
    }

    private static File payloadFile(int account, long dialogId, int messageId) {
        return new File(directory(), account + "_d" + dialogId + "_m" + messageId + ".media");
    }

    private static File directory() {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return new File(DIR_NAME);
        }
        File directory = new File(context.getFilesDir(), DIR_NAME);
        if (!directory.exists()) {
            directory.mkdirs();
        }
        return directory;
    }

    private static SharedPreferences getPreferences() {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return null;
        }
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
