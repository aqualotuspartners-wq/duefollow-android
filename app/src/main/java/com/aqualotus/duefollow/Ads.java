package com.aqualotus.duefollow;

import android.app.Activity;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/** Consent, Mobile Ads startup, and free-user banner and interstitial ads. */
final class Ads {
    private static final String TAG = "DueFollow";
    private static final AtomicBoolean MOBILE_ADS_STARTED = new AtomicBoolean(false);
    private static boolean sessionCounted;

    private final Activity activity;
    private final BooleanSupplier pro;
    private final ConsentInformation consent;
    private Runnable privacyUi = () -> {};
    private FrameLayout slot;
    private boolean onMainScreen;
    private AdView banner;
    private InterstitialAd interstitial;
    private boolean interstitialLoading;
    private int generation;
    private boolean privacyKnown;
    private boolean privacyRequired;

    Ads(Activity activity, BooleanSupplier pro) {
        this.activity = activity;
        this.pro = pro;
        consent = UserMessagingPlatform.getConsentInformation(activity);
    }

    void setPrivacyUi(Runnable privacyUi) {
        this.privacyUi = privacyUi;
    }

    void start() {
        noteSession();
        ConsentRequestParameters params = new ConsentRequestParameters.Builder().build();
        consent.requestConsentInfoUpdate(activity, params, () -> onUi(() ->
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,
                formError -> onUi(this::onConsentSettled))),
            error -> onUi(this::onConsentSettled));
        if (consent.canRequestAds()) onConsentSettled();
    }

    boolean isPrivacyOptionsRequired() {
        return AdPolicy.showPrivacyOptions(consent.getPrivacyOptionsRequirementStatus()
            == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED);
    }

    void showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity,
            formError -> onUi(this::onConsentSettled));
    }

    void bindMainScreen(FrameLayout slot) {
        destroyBanner();
        this.slot = slot;
        onMainScreen = true;
        loadEligibleAds();
    }

    void unbindMainScreen() {
        onMainScreen = false;
        destroyBanner();
        slot = null;
    }

    void onBecameFree() {
        onConsentSettled();
    }

    /** Drops any loaded or visible banner and forgets a preloaded interstitial. */
    void stop() {
        generation++;
        interstitial = null;
        interstitialLoading = false;
        destroyBanner();
    }

    void afterInvoiceSaved() {
        long now = System.currentTimeMillis();
        SharedPreferences prefs = Reminders.store(activity);
        boolean show = AdPolicy.shouldShowInterstitial(pro.getAsBoolean(), consent.canRequestAds(),
            sessionCount(), now, prefs.getLong(AdPolicy.PREF_LAST_INTERSTITIAL, 0),
            interstitial != null);
        if (!show) {
            loadEligibleAds();
            return;
        }
        InterstitialAd ad = interstitial;
        interstitial = null;
        int shownGeneration = generation;
        prefs.edit().putLong(AdPolicy.PREF_LAST_INTERSTITIAL, now).apply();
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdFailedToShowFullScreenContent(AdError error) {
                Reminders.store(activity).edit().remove(AdPolicy.PREF_LAST_INTERSTITIAL).apply();
                if (shownGeneration == generation) loadInterstitial();
            }
            @Override public void onAdDismissedFullScreenContent() {
                if (shownGeneration == generation) loadInterstitial();
            }
        });
        if (pro.getAsBoolean() || !consent.canRequestAds() || shownGeneration != generation) {
            Reminders.store(activity).edit().remove(AdPolicy.PREF_LAST_INTERSTITIAL).apply();
            return;
        }
        ad.show(activity);
    }

    void pause() {
        if (banner != null) banner.pause();
    }

    void resume() {
        if (banner != null) banner.resume();
    }

    void destroy() {
        generation++;
        interstitial = null;
        destroyBanner();
    }

    private void onConsentSettled() {
        notifyPrivacyUi();
        if (pro.getAsBoolean() || !consent.canRequestAds()) {
            if (!consent.canRequestAds()) stop();
            return;
        }
        if (MOBILE_ADS_STARTED.compareAndSet(false, true)) {
            MobileAds.initialize(activity.getApplicationContext(), status -> onUi(this::loadEligibleAds));
        }
        loadEligibleAds();
    }

    private void notifyPrivacyUi() {
        boolean required = isPrivacyOptionsRequired();
        if (privacyKnown && required == privacyRequired) return;
        privacyKnown = true;
        privacyRequired = required;
        privacyUi.run();
    }

    private void loadEligibleAds() {
        if (!alive() || pro.getAsBoolean() || !consent.canRequestAds() || !MOBILE_ADS_STARTED.get()) return;
        attachBanner();
        loadInterstitial();
    }

    private void attachBanner() {
        if (banner != null || slot == null) return;
        if (!AdPolicy.shouldShowBanner(pro.getAsBoolean(), consent.canRequestAds(), onMainScreen)) return;
        FrameLayout target = slot;
        target.post(() -> {
            if (slot != target || banner != null || !alive()) return;
            if (!AdPolicy.shouldShowBanner(pro.getAsBoolean(), consent.canRequestAds(), onMainScreen)) return;
            int widthPx = target.getWidth();
            float density = activity.getResources().getDisplayMetrics().density;
            if (widthPx <= 0) widthPx = activity.getResources().getDisplayMetrics().widthPixels;
            int widthDp = Math.max(1, Math.round(widthPx / density));
            AdView view = new AdView(activity);
            view.setAdUnitId(AdIds.banner(BuildConfig.DEBUG));
            view.setAdSize(AdSize.getLargeAnchoredAdaptiveBannerAdSize(activity, widthDp));
            view.setAdListener(new AdListener() {
                @Override public void onAdLoaded() {
                    if (slot == target && AdPolicy.shouldShowBanner(
                        pro.getAsBoolean(), consent.canRequestAds(), onMainScreen))
                        target.setVisibility(View.VISIBLE);
                    else destroyBanner();
                }
                @Override public void onAdFailedToLoad(LoadAdError error) {
                    Log.w(TAG, "Banner failed to load");
                    if (slot == target) target.setVisibility(View.GONE);
                }
            });
            target.removeAllViews();
            target.addView(view, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
            banner = view;
            view.loadAd(new AdRequest.Builder().build());
        });
    }

    private void loadInterstitial() {
        if (interstitial != null || interstitialLoading || !alive()) return;
        if (!AdPolicy.shouldLoadInterstitial(pro.getAsBoolean(), consent.canRequestAds(), sessionCount()))
            return;
        interstitialLoading = true;
        int requestedGeneration = generation;
        InterstitialAd.load(activity, AdIds.interstitial(BuildConfig.DEBUG), new AdRequest.Builder().build(),
            new InterstitialAdLoadCallback() {
                @Override public void onAdLoaded(InterstitialAd ad) {
                    interstitialLoading = false;
                    if (requestedGeneration != generation || !alive() || pro.getAsBoolean()
                        || !consent.canRequestAds()) return;
                    interstitial = ad;
                }
                @Override public void onAdFailedToLoad(LoadAdError error) {
                    interstitialLoading = false;
                    interstitial = null;
                    Log.w(TAG, "Interstitial failed to load");
                }
            });
    }

    private void destroyBanner() {
        if (banner != null) {
            banner.destroy();
            banner = null;
        }
        if (slot != null) {
            slot.removeAllViews();
            slot.setVisibility(View.GONE);
        }
    }

    private void noteSession() {
        if (sessionCounted) return;
        sessionCounted = true;
        SharedPreferences prefs = Reminders.store(activity);
        int next = AdPolicy.recordedSession(prefs.getInt(AdPolicy.PREF_SESSIONS, 0), false);
        prefs.edit().putInt(AdPolicy.PREF_SESSIONS, next).apply();
    }

    private int sessionCount() {
        return Reminders.store(activity).getInt(AdPolicy.PREF_SESSIONS, 1);
    }

    private boolean alive() {
        return !activity.isDestroyed() && !activity.isFinishing();
    }

    private void onUi(Runnable action) {
        activity.runOnUiThread(() -> {
            if (alive()) action.run();
        });
    }
}
