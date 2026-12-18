package com.robrun.sentinel.vision;

import nu.pattern.OpenCV;

public final class OpenCvRuntime {

    private static boolean loaded = false;

    private OpenCvRuntime() {
    }

    public static synchronized void load() {
        if (!loaded) {
            OpenCV.loadLocally();
            loaded = true;
        }
    }
}