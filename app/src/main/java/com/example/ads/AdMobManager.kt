package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.CarbonMidnight
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class AdMobManager(context: Context) {
    private val appContext = context.applicationContext
    private val interstitialUnitId = appContext.getString(R.string.admob_interstitial_id)
    private val rewardedUnitId = appContext.getString(R.string.admob_rewarded_id)

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var runsSinceInterstitial = 0

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _isInitialized = MutableStateFlow(globalInitialized.value)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    suspend fun initialize() {
        initMutex.withLock {
            if (_isInitialized.value && globalInitialized.value) return
            withContext(Dispatchers.IO) {
                clearStaleVariationsSeeds(appContext)
                runCatching {
                    withTimeoutOrNull(6_000L) {
                        suspendCancellableCoroutine { continuation ->
                            MobileAds.initialize(appContext) {
                                if (continuation.isActive) {
                                    continuation.resume(Unit)
                                }
                            }
                        }
                    }
                }.onFailure {
                    Log.w(TAG, "MobileAds initialization warning: ${it.message}")
                }
            }
            _isInitialized.value = true
            _globalInitialized.value = true
            withContext(Dispatchers.Main) {
                runCatching {
                    preloadInterstitial()
                    preloadRewarded()
                }
            }
        }
    }

    fun preloadInterstitial() {
        if (interstitialAd != null) return
        val request = AdRequest.Builder().build()
        InterstitialAd.load(
            appContext,
            interstitialUnitId,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    _isInterstitialReady.value = true
                    Log.d(TAG, "Interstitial ad loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    _isInterstitialReady.value = false
                    Log.w(TAG, "Interstitial failed to load: ${error.message}")
                }
            }
        )
    }

    fun preloadRewarded() {
        if (rewardedAd != null) return
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            rewardedUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    _isRewardedReady.value = true
                    Log.d(TAG, "Rewarded ad loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    _isRewardedReady.value = false
                    Log.w(TAG, "Rewarded failed to load: ${error.message}")
                }
            }
        )
    }

    fun showInterstitialEverySecondRun(activity: Activity?, onFinished: () -> Unit) {
        runsSinceInterstitial++
        val ad = interstitialAd
        if (activity == null || ad == null || runsSinceInterstitial < 2) {
            if (ad == null) preloadInterstitial()
            onFinished()
            return
        }
        runsSinceInterstitial = 0
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _isInterstitialReady.value = false
                preloadInterstitial()
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                _isInterstitialReady.value = false
                preloadInterstitial()
                onFinished()
            }
        }
        ad.show(activity)
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onDismissedWithoutReward: () -> Unit = {},
        onNotReady: () -> Unit = {}
    ) {
        val ad = rewardedAd
        if (activity == null || ad == null) {
            preloadRewarded()
            onNotReady()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
                if (earned) onRewardEarned() else onDismissedWithoutReward()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
                onNotReady()
            }
        }
        ad.show(activity) {
            earned = true
        }
    }

    companion object {
        private const val TAG = "AdMobManager"
        private val initMutex = Mutex()
        private val _globalInitialized = MutableStateFlow(false)
        val globalInitialized: StateFlow<Boolean> = _globalInitialized.asStateFlow()

        private fun clearStaleVariationsSeeds(context: Context) {
            runCatching {
                val webViewDir = File(context.dataDir, "app_webview")
                if (webViewDir.exists() && webViewDir.isDirectory) {
                    listOf("variations_seed", "variations_seed_new").forEach { name ->
                        val seedFile = File(webViewDir, name)
                        if (seedFile.exists() && seedFile.isFile) {
                            seedFile.delete()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdMobBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bannerUnitId = remember { context.getString(R.string.admob_banner_id) }
    val adsInitialized by AdMobManager.globalInitialized.collectAsState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(CarbonMidnight)
            .testTag("admob_banner_container"),
        contentAlignment = Alignment.Center
    ) {
        if (adsInitialized) {
            val widthDp = maxWidth.value.toInt().coerceAtLeast(320)
            val adView = remember(context, widthDp) {
                runCatching {
                    AdView(context).apply {
                        adUnitId = bannerUnitId
                        val adaptiveSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
                        setAdSize(adaptiveSize)
                    }
                }.getOrNull()
            }

            if (adView != null) {
                LaunchedEffect(adView) {
                    runCatching { adView.loadAd(AdRequest.Builder().build()) }
                }

                DisposableEffect(adView) {
                    runCatching { adView.resume() }
                    onDispose {
                        runCatching {
                            adView.pause()
                            adView.destroy()
                        }
                    }
                }

                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
