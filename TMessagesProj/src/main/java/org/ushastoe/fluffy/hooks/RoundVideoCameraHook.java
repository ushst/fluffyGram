package org.ushastoe.fluffy.hooks;

import android.content.Context;
import android.graphics.Canvas;

import org.telegram.utils.recorder.round.RoundVideoSession;
import org.ushastoe.fluffy.patches.RoundVideoCameraPatch;

public final class RoundVideoCameraHook {

    private RoundVideoCameraHook() {
    }

    public static RoundVideoSession.CameraFacing resolveInitialFacing(RoundVideoSession.CameraFacing lastUsed) {
        return RoundVideoCameraPatch.resolveInitialFacing(lastUsed);
    }

    public static void onRoundVideoCameraSwitched(RoundVideoSession.CameraFacing facing) {
        RoundVideoCameraPatch.setCurrentFrontCamera(facing == RoundVideoSession.CameraFacing.FRONT);
    }

    public static void drawVideoCameraBadge(Canvas canvas, boolean videoMode, int width, int height) {
        RoundVideoCameraPatch.drawVideoCameraBadge(canvas, videoMode, width, height);
    }

    public static CharSequence getRecordButtonContentDescription(Context context, boolean videoMode) {
        return RoundVideoCameraPatch.getRecordButtonContentDescription(context, videoMode);
    }
}
