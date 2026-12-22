package com.example.worldcup2026.ui

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.unity3d.mediation.LevelPlay
import com.unity3d.mediation.LevelPlayAdError
import com.unity3d.mediation.LevelPlayAdInfo
import com.unity3d.mediation.LevelPlayAdSize
import com.unity3d.mediation.LevelPlayConfiguration
import com.unity3d.mediation.LevelPlayInitError
import com.unity3d.mediation.LevelPlayInitListener
import com.unity3d.mediation.LevelPlayInitRequest
import com.unity3d.mediation.banner.LevelPlayBannerAdView
import com.unity3d.mediation.banner.LevelPlayBannerAdViewListener
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAd
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAdListener
import com.unity3d.mediation.rewarded.LevelPlayReward
import com.unity3d.mediation.rewarded.LevelPlayRewardedAd
import com.unity3d.mediation.rewarded.LevelPlayRewardedAdListener

object UnityAdsManager {
    const val APP_KEY = "2a3974c3d"
    const val REWARDED_AD_UNIT_ID = "iqyn98hhbdlj7pgu"
    const val INTERSTITIAL_AD_UNIT_ID = "s3s09edgu2em13x8"
    const val BANNER_AD_UNIT_ID = "gumft3sxfh332xah"

    @Volatile
    private var isInitialized = false

    @Volatile
    private var isInitializing = false

    private var interstitialAd: LevelPlayInterstitialAd? = null
    private var rewardedAd: LevelPlayRewardedAd? = null
    private var pendingRewardGranted: (() -> Unit)? = null
    private var pendingRewardFallback: (() -> Unit)? = null
    private var pendingInterstitialComplete: (() -> Unit)? = null
    private var pendingInterstitialFallback: (() -> Unit)? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun init(context: Context) {
        if (com.example.worldcup2026.BuildConfig.IS_BETA) return
        if (isInitialized) {
            loadRewardedAd()
            loadInterstitialAd()
            return
        }
        if (isInitializing) return
        isInitializing = true

        val initRequest = LevelPlayInitRequest.Builder(APP_KEY).build()
        LevelPlay.init(
            context.applicationContext,
            initRequest,
            object : LevelPlayInitListener {
                override fun onInitSuccess(configuration: LevelPlayConfiguration) {
                    android.util.Log.d("UnityAdsManager", "✅ LevelPlay Inicializado (AppKey: $APP_KEY)")
                    isInitialized = true
                    isInitializing = false
                    mainHandler.post {
                        setupRewardedAd()
                        setupInterstitialAd()
                    }
                }

                override fun onInitFailed(error: LevelPlayInitError) {
                    android.util.Log.e("UnityAdsManager", "❌ Error al inicializar LevelPlay: ${error.errorCode} | ${error.errorMessage}")
                    isInitialized = false
                    isInitializing = false
                }
            }
        )
    }

    private fun setupRewardedAd() {
        if (rewardedAd != null) {
            if (rewardedAd?.isAdReady() != true) rewardedAd?.loadAd()
            return
        }
        rewardedAd = LevelPlayRewardedAd(REWARDED_AD_UNIT_ID).apply {
            setListener(object : LevelPlayRewardedAdListener {
                override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                    android.util.Log.d("UnityAdsManager", "✅ Video Recompensado CARGADO: ${adInfo.getAdUnitId()}")
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    android.util.Log.w("UnityAdsManager", "⚠️ Falló carga Video Recompensado: ${error.getErrorCode()} | ${error.getErrorMessage()}")
                }

                override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {}

                override fun onAdDisplayFailed(error: LevelPlayAdError, adInfo: LevelPlayAdInfo) {
                    val fallback = pendingRewardFallback
                    pendingRewardGranted = null
                    pendingRewardFallback = null
                    fallback?.invoke()
                    loadAd()
                }

                override fun onAdClicked(adInfo: LevelPlayAdInfo) {}

                override fun onAdClosed(adInfo: LevelPlayAdInfo) {
                    pendingRewardGranted = null
                    pendingRewardFallback = null
                    loadAd()
                }

                override fun onAdRewarded(reward: LevelPlayReward, adInfo: LevelPlayAdInfo) {
                    val granted = pendingRewardGranted
                    pendingRewardGranted = null
                    pendingRewardFallback = null
                    granted?.invoke()
                }
            })
            loadAd()
        }
    }

    private fun setupInterstitialAd() {
        if (interstitialAd != null) {
            if (interstitialAd?.isAdReady() != true) interstitialAd?.loadAd()
            return
        }
        interstitialAd = LevelPlayInterstitialAd(INTERSTITIAL_AD_UNIT_ID).apply {
            setListener(object : LevelPlayInterstitialAdListener {
                override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                    android.util.Log.d("UnityAdsManager", "✅ Intersticial CARGADO: ${adInfo.getAdUnitId()}")
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    android.util.Log.w("UnityAdsManager", "⚠️ Falló carga Intersticial: ${error.getErrorCode()} | ${error.getErrorMessage()}")
                }

                override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {}

                override fun onAdDisplayFailed(error: LevelPlayAdError, adInfo: LevelPlayAdInfo) {
                    val fallback = pendingInterstitialFallback
                    pendingInterstitialComplete = null
                    pendingInterstitialFallback = null
                    fallback?.invoke()
                    loadAd()
                }

                override fun onAdClicked(adInfo: LevelPlayAdInfo) {}

                override fun onAdClosed(adInfo: LevelPlayAdInfo) {
                    val complete = pendingInterstitialComplete
                    pendingInterstitialComplete = null
                    pendingInterstitialFallback = null
                    complete?.invoke()
                    loadAd()
                }
            })
            loadAd()
        }
    }

    fun loadRewardedAd() {
        if (com.example.worldcup2026.BuildConfig.IS_BETA) return
        if (!isInitialized) return
        mainHandler.post { setupRewardedAd() }
    }

    fun loadInterstitialAd() {
        if (com.example.worldcup2026.BuildConfig.IS_BETA) return
        if (!isInitialized) return
        mainHandler.post { setupInterstitialAd() }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardGranted: () -> Unit,
        onFallback: () -> Unit,
        rewardToastMessage: String = "🎉 ¡2 horas sin publicidad activadas!"
    ) {
        if (!isInitialized) {
            init(activity)
            onFallback()
            return
        }
        val ad = rewardedAd
        if (ad == null || !ad.isAdReady()) {
            loadRewardedAd()
            onFallback()
            return
        }

        pendingRewardGranted = {
            onRewardGranted()
            Toast.makeText(activity, rewardToastMessage, Toast.LENGTH_SHORT).show()
        }
        pendingRewardFallback = onFallback
        ad.showAd(activity)
    }

    fun showInterstitialAd(context: Context, onComplete: () -> Unit, onFallback: () -> Unit) {
        val activity = context as? Activity
        if (activity == null) {
            onFallback()
            return
        }
        if (!isInitialized) {
            init(activity)
            onFallback()
            return
        }
        val ad = interstitialAd
        if (ad == null || !ad.isAdReady()) {
            loadInterstitialAd()
            onFallback()
            return
        }

        pendingInterstitialComplete = onComplete
        pendingInterstitialFallback = onFallback
        ad.showAd(activity)
    }

    fun isReady(): Boolean = isInitialized
}

@Composable
fun UnityBannerView(modifier: Modifier = Modifier, onBannerFailed: () -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? Activity

    if (activity != null && UnityAdsManager.isReady()) {
        AndroidView(
            modifier = modifier
                .fillMaxWidth()
                .height(50.dp),
            factory = { _ ->
                LevelPlayBannerAdView(activity, UnityAdsManager.BANNER_AD_UNIT_ID).apply {
                    setAdSize(LevelPlayAdSize.BANNER)
                    setBannerListener(object : LevelPlayBannerAdViewListener {
                        override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                            android.util.Log.d("UnityAdsManager", "✅ Banner LevelPlay CARGADO")
                        }

                        override fun onAdLoadFailed(error: LevelPlayAdError) {
                            android.util.Log.w("UnityAdsManager", "⚠️ Falló Banner LevelPlay: ${error.getErrorCode()} | ${error.getErrorMessage()}")
                            onBannerFailed()
                        }

                        override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {}
                        override fun onAdDisplayFailed(adInfo: LevelPlayAdInfo, error: LevelPlayAdError) {}
                        override fun onAdClicked(adInfo: LevelPlayAdInfo) {}
                        override fun onAdLeftApplication(adInfo: LevelPlayAdInfo) {}
                        override fun onAdExpanded(adInfo: LevelPlayAdInfo) {}
                        override fun onAdCollapsed(adInfo: LevelPlayAdInfo) {}
                    })
                    loadAd()
                }
            },
            onRelease = { bannerView ->
                bannerView.destroy()
            }
        )
    } else {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            onBannerFailed()
        }
    }
}
