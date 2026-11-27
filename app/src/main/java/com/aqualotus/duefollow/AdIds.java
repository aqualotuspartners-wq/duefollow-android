package com.aqualotus.duefollow;

/** Release ids are the DueFollow AdMob app. Debug builds use Google's official demo ids. */
public final class AdIds {
    public static final String TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713";
    public static final String TEST_BANNER = "ca-app-pub-3940256099942544/9214589741";
    public static final String TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712";
    public static final String RELEASE_APP_ID = "ca-app-pub-3956817331315524~4610360972";
    public static final String RELEASE_BANNER = "ca-app-pub-3956817331315524/1545213932";
    public static final String RELEASE_INTERSTITIAL = "ca-app-pub-3956817331315524/2451101491";

    private AdIds() {}

    public static String appId(boolean debug) {
        return debug ? TEST_APP_ID : RELEASE_APP_ID;
    }

    public static String banner(boolean debug) {
        return debug ? TEST_BANNER : RELEASE_BANNER;
    }

    public static String interstitial(boolean debug) {
        return debug ? TEST_INTERSTITIAL : RELEASE_INTERSTITIAL;
    }
}
