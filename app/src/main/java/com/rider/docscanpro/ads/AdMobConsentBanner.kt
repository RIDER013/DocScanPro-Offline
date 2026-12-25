package com.rider.docscanpro.ads

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.FormError
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.ConsentInformation
import com.google.android.ump.UserMessagingPlatform

/** Consent-gated test banner. Replace demo IDs only after configuring a real AdMob app. */
@Composable
fun AdMobConsentBanner() {
    val context = LocalContext.current
    val activity = context as? Activity ?: return
    var mayRequestAds by remember { mutableStateOf(false) }
    var showPrivacyOptions by remember { mutableStateOf(false) }
    var adsInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(activity) {
        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        fun refreshConsent() {
            mayRequestAds = consentInformation.canRequestAds()
            showPrivacyOptions = consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            if (mayRequestAds && !adsInitialized) {
                MobileAds.initialize(activity) { }
                adsInitialized = true
            }
        }
        val parameters = ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            activity,
            parameters,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    refreshConsent()
                }
            },
            { _: FormError ->
                // A previous valid consent may still allow ad requests when the update fails.
                refreshConsent()
            }
        )
        refreshConsent()
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (mayRequestAds && adsInitialized) {
            val adView = remember {
                AdView(activity).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = TEST_BANNER_AD_UNIT_ID
                    loadAd(AdRequest.Builder().build())
                }
            }
            AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth())
            DisposableEffect(adView) {
                onDispose { adView.destroy() }
            }
        }
        if (showPrivacyOptions) {
            OutlinedButton(
                onClick = {
                    UserMessagingPlatform.showPrivacyOptionsForm(activity) { _: FormError? ->
                        val consent = UserMessagingPlatform.getConsentInformation(activity)
                        mayRequestAds = consent.canRequestAds()
                    }
                }
            ) { Text("Privacy options") }
        }
    }
}

const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
const val TEST_ADMOB_APPLICATION_ID = "ca-app-pub-3940256099942544~3347511713"
