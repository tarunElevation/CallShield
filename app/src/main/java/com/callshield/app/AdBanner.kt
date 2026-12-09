package com.callshield.app

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds

object AdIds {
    // TEST IDs. असली ID आने पर यहीं बदलनी हैं।
    const val BANNER = "ca-app-pub-3940256099942544/6300978111"
}

@Composable
fun AdBanner() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { try { MobileAds.initialize(ctx) } catch (_: Throwable) {} }
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        AndroidView(factory = { c ->
            AdView(c).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdIds.BANNER
                loadAd(AdRequest.Builder().build())
            }
        })
    }
}
