package com.arupakaman.rutodesu.ads

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.lifecycleScope
import com.arupakaman.rutodesu.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentInformation.PrivacyOptionsRequirementStatus
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Asks for ad consent where the law requires it, then loads ads. The app works the same if any of it fails. */
class Ads(private val activity: ComponentActivity) {

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private var isStarted = false

    /** True once ads may be requested. */
    var isReady by mutableStateOf(false)
        private set

    /** True where users must be able to change their ad consent later, for example in the EU. */
    var isPrivacyChoiceRequired by mutableStateOf(false)
        private set

    fun initialize() {
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    error?.let { Log.w(TAG, "Consent form: ${it.message}") }
                    onConsentChange()
                }
            },
            { error ->
                Log.w(TAG, "Consent update: ${error.message}")
                onConsentChange()
            }
        )
        // Consent given in an earlier session is enough to start without waiting for the network.
        onConsentChange()
    }

    fun showPrivacyChoices() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            error?.let { Log.w(TAG, "Privacy form: ${it.message}") }
            onConsentChange()
        }
    }

    private fun onConsentChange() {
        isPrivacyChoiceRequired =
            consent.privacyOptionsRequirementStatus == PrivacyOptionsRequirementStatus.REQUIRED
        if (isStarted || !consent.canRequestAds()) return
        isStarted = true
        activity.lifecycleScope.launch {
            // Reads from disk, so keep it off the main thread.
            withContext(Dispatchers.IO) { MobileAds.initialize(activity.applicationContext) }
            isReady = true
        }
    }

    private companion object {
        const val TAG = "Ads"
    }
}

/**
 * A banner as wide as its container, with [spacing] around it. It takes no space if no ad is available.
 * Keep it clear of buttons, and never over other content: AdMob restricts apps that do that.
 */
@Composable
fun BannerAd(ads: Ads, spacing: PaddingValues) {
    var hasFailed by remember { mutableStateOf(false) }
    if (!ads.isReady || hasFailed) return
    BoxWithConstraints(Modifier.padding(spacing).fillMaxWidth()) {
        val width = maxWidth.value.toInt()
        // The size of an AdView is fixed, so a new width needs a new view.
        key(width) { Banner(width, onFail = { hasFailed = true }) }
    }
}

@Composable
private fun Banner(width: Int, onFail: () -> Unit) {
    val context = LocalContext.current
    val unitId = stringResource(R.string.key_ad_mob_banner_id)
    val adView = remember {
        AdView(context).apply {
            setAdSize(AdSize.getInlineAdaptiveBannerAdSize(width, MAX_BANNER_HEIGHT))
            adUnitId = unitId
            adListener = object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w("Ads", "Banner: ${error.message}")
                    onFail()
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }
    LifecycleResumeEffect(adView) {
        adView.resume()
        onPauseOrDispose { adView.pause() }
    }
    // The space is kept while the ad loads, so nothing moves when it appears.
    AndroidView(
        factory = { adView },
        onRelease = AdView::destroy,
        modifier = Modifier.fillMaxWidth().height(MAX_BANNER_HEIGHT.dp)
    )
}

private const val MAX_BANNER_HEIGHT = 60
