package com.aqualotus.duefollow;

/**
 * Ads are for free users only. The banner is limited to the main screen.
 * An interstitial can show after an invoice save, but never during the first
 * app session and at most once every three minutes.
 */
public final class AdPolicy {
    public static final long INTERSTITIAL_INTERVAL_MS = 3L * 60L * 1000L;
    public static final String PREF_SESSIONS = "ad_sessions";
    public static final String PREF_LAST_INTERSTITIAL = "ad_interstitial_at";

    private AdPolicy() {}

    public static int recordedSession(int storedCount, boolean alreadyCountedThisProcess) {
        int stored = Math.max(0, storedCount);
        return alreadyCountedThisProcess ? stored : stored + 1;
    }

    public static boolean shouldShowBanner(boolean pro, boolean canRequestAds, boolean onMainScreen) {
        return !pro && canRequestAds && onMainScreen;
    }

    public static boolean shouldLoadInterstitial(boolean pro, boolean canRequestAds, int sessionCount) {
        return !pro && canRequestAds && sessionCount >= 2;
    }

    public static boolean shouldShowInterstitial(boolean pro, boolean canRequestAds, int sessionCount,
            long nowMs, long lastShownMs, boolean loaded) {
        if (!shouldLoadInterstitial(pro, canRequestAds, sessionCount) || !loaded) return false;
        return lastShownMs <= 0 || nowMs - lastShownMs >= INTERSTITIAL_INTERVAL_MS;
    }

    public static boolean showPrivacyOptions(boolean required) {
        return required;
    }
}
