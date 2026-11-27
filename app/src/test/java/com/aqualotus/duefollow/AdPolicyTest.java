package com.aqualotus.duefollow;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AdPolicyTest {
    @Test public void debugBuildSelectsOfficialGoogleTestIds() {
        assertEquals("ca-app-pub-3940256099942544~3347511713", AdIds.appId(true));
        assertEquals("ca-app-pub-3940256099942544/9214589741", AdIds.banner(true));
        assertEquals("ca-app-pub-3940256099942544/1033173712", AdIds.interstitial(true));
    }

    @Test public void releaseBuildSelectsDueFollowAdIds() {
        assertEquals("ca-app-pub-3956817331315524~4610360972", AdIds.appId(false));
        assertTrue(AdIds.appId(false).contains("~4610360972"));
        assertEquals("ca-app-pub-3956817331315524/1545213932", AdIds.banner(false));
        assertEquals("ca-app-pub-3956817331315524/2451101491", AdIds.interstitial(false));
    }

    @Test public void testAndReleaseIdsDiffer() {
        assertFalse(AdIds.appId(true).equals(AdIds.appId(false)));
        assertFalse(AdIds.banner(true).equals(AdIds.banner(false)));
        assertFalse(AdIds.interstitial(true).equals(AdIds.interstitial(false)));
    }

    @Test public void bannerIsOnlyForFreeUsersOnTheMainScreenWhenAdsAreAllowed() {
        assertTrue(AdPolicy.shouldShowBanner(false, true, true));
        assertFalse(AdPolicy.shouldShowBanner(true, true, true));
        assertFalse(AdPolicy.shouldShowBanner(false, false, true));
        assertFalse(AdPolicy.shouldShowBanner(false, true, false));
    }

    @Test public void interstitialIsNeverRequestedOnTheFirstSession() {
        assertFalse(AdPolicy.shouldLoadInterstitial(false, true, 0));
        assertFalse(AdPolicy.shouldLoadInterstitial(false, true, 1));
        assertTrue(AdPolicy.shouldLoadInterstitial(false, true, 2));
        assertFalse(AdPolicy.shouldShowInterstitial(false, true, 1, 10_000, 0, true));
    }

    @Test public void proAndMissingConsentNeverShowAnInterstitial() {
        long now = 1_000_000;
        assertFalse(AdPolicy.shouldShowInterstitial(true, true, 4, now, 0, true));
        assertFalse(AdPolicy.shouldShowInterstitial(false, false, 4, now, 0, true));
        assertFalse(AdPolicy.shouldLoadInterstitial(true, true, 4));
        assertFalse(AdPolicy.shouldLoadInterstitial(false, false, 4));
    }

    @Test public void interstitialNeedsALoadedAd() {
        assertFalse(AdPolicy.shouldShowInterstitial(false, true, 3, 500_000, 0, false));
    }

    @Test public void interstitialWaitsThreeMinutes() {
        assertEquals(180_000L, AdPolicy.INTERSTITIAL_INTERVAL_MS);
        long last = 1_000_000L;
        assertFalse(AdPolicy.shouldShowInterstitial(false, true, 2, last + 179_999L, last, true));
        assertTrue(AdPolicy.shouldShowInterstitial(false, true, 2, last + 180_000L, last, true));
        assertTrue(AdPolicy.shouldShowInterstitial(false, true, 2, last + 180_000L, 0, true));
        assertFalse(AdPolicy.shouldShowInterstitial(false, true, 2, last - 1, last, true));
    }

    @Test public void aProcessCountsOneSession() {
        assertEquals(1, AdPolicy.recordedSession(0, false));
        assertEquals(1, AdPolicy.recordedSession(1, true));
        assertEquals(2, AdPolicy.recordedSession(1, false));
        assertEquals(0, AdPolicy.recordedSession(-4, true));
    }

    @Test public void privacyOptionsEntryOnlyWhenRequired() {
        assertTrue(AdPolicy.showPrivacyOptions(true));
        assertFalse(AdPolicy.showPrivacyOptions(false));
    }
}
