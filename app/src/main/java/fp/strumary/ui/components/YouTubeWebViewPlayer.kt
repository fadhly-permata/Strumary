package fp.strumary.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import fp.strumary.util.AppLogger

class YouTubeJSBridge(
    private val onProgress: (Float, Float) -> Unit,
    private val onStateChange: (Boolean) -> Unit
) {
    @JavascriptInterface
    fun onTimeUpdate(currentTime: Float, duration: Float) {
        onProgress(currentTime, duration)
    }

    @JavascriptInterface
    fun onStateChange(isPlaying: Boolean) {
        onStateChange(isPlaying)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeWebViewPlayer(
    videoId: String,
    isPlaying: Boolean,
    seekToSec: Float? = null,
    playbackRate: Float = 1.0f,
    pitchSemitones: Int = 0,
    modifier: Modifier = Modifier,
    onProgressUpdate: (Float, Float) -> Unit = { _, _ -> },
    onStateChanged: (Boolean) -> Unit = {}
) {
    var loadedKey by remember { mutableStateOf("") }

    val safeVideoId = if (videoId.isNotBlank()) videoId else "ye5BuYf8q4o"
    
    val htmlContent = remember(safeVideoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                body, html { width: 100%; height: 100%; background-color: #000; overflow: hidden; }
                #player { width: 100%; height: 100%; }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script>
                var tag = document.createElement('script');
                tag.src = "https://www.youtube.com/iframe_api";
                var firstScriptTag = document.getElementsByTagName('script')[0];
                firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

                var player;
                var currentRate = 1.0;
                var currentPitchSemitones = 0;

                function onYouTubeIframeAPIReady() {
                    player = new YT.Player('player', {
                        height: '100%',
                        width: '100%',
                        videoId: '$safeVideoId',
                        playerVars: {
                            'autoplay': 1,
                            'playsinline': 1,
                            'controls': 1,
                            'rel': 0,
                            'modestbranding': 1,
                            'enablejsapi': 1,
                            'origin': 'https://www.youtube-nocookie.com'
                        },
                        events: {
                            'onReady': onPlayerReady,
                            'onStateChange': onPlayerStateChange
                        }
                    });
                }

                function onPlayerReady(event) {
                    if (window.isKotlinPlaying) {
                        if (player && typeof player.playVideo === 'function') {
                            player.playVideo();
                        }
                    }
                    updateAudioPitchAndRate(currentRate, currentPitchSemitones);
                }

                function onPlayerStateChange(event) {
                    if (window.AndroidBridge) {
                        if (event.data === YT.PlayerState.ENDED) {
                            window.AndroidBridge.onStateChange(false);
                        }
                    }
                    updateAudioPitchAndRate(currentRate, currentPitchSemitones);
                }

                function findVideoElement() {
                    try {
                        var v = document.querySelector('video');
                        if (v) return v;
                    } catch(e) {}

                    try {
                        if (player && typeof player.getIframe === 'function') {
                            var iframe = player.getIframe();
                            if (iframe) {
                                try {
                                    var doc = iframe.contentDocument || (iframe.contentWindow && iframe.contentWindow.document);
                                    if (doc) {
                                        var iv = doc.querySelector('video');
                                        if (iv) return iv;
                                    }
                                } catch(e) {}
                            }
                        }
                    } catch(e) {}

                    try {
                        var iframes = document.querySelectorAll('iframe');
                        for (var i = 0; i < iframes.length; i++) {
                            try {
                                var doc = iframes[i].contentDocument || (iframes[i].contentWindow && iframes[i].contentWindow.document);
                                if (doc) {
                                    var iv = doc.querySelector('video');
                                    if (iv) return iv;
                                }
                            } catch(e) {}
                        }
                    } catch(e) {}
                    return null;
                }

                function updateAudioPitchAndRate(rate, pitchSemitones) {
                    currentRate = rate;
                    currentPitchSemitones = pitchSemitones;

                    try {
                        var video = findVideoElement();
                        var pitchFactor = Math.pow(2, pitchSemitones / 12.0);

                        if (video) {
                            if (pitchSemitones !== 0) {
                                if ('preservesPitch' in video) video.preservesPitch = false;
                                if ('webkitPreservesPitch' in video) video.webkitPreservesPitch = false;
                                if ('mozPreservesPitch' in video) video.mozPreservesPitch = false;
                                video.playbackRate = rate * pitchFactor;
                            } else {
                                if ('preservesPitch' in video) video.preservesPitch = true;
                                if ('webkitPreservesPitch' in video) video.webkitPreservesPitch = true;
                                if ('mozPreservesPitch' in video) video.mozPreservesPitch = true;
                                video.playbackRate = rate;
                            }
                        }
                    } catch(e) {}

                    try {
                        if (player && typeof player.setPlaybackRate === 'function') {
                            if (pitchSemitones === 0) {
                                player.setPlaybackRate(rate);
                            }
                        }
                    } catch(e) {}
                }

                setInterval(function() {
                    try {
                        if (player && typeof player.getCurrentTime === 'function') {
                            var curr = player.getCurrentTime() || 0;
                            var dur = player.getDuration() || 0;
                            if (window.AndroidBridge && dur > 0) {
                                window.AndroidBridge.onTimeUpdate(curr, dur);
                            }
                        }
                    } catch(e) {}

                    try {
                        var video = findVideoElement();
                        if (video) {
                            var pitchFactor = Math.pow(2, currentPitchSemitones / 12.0);
                            if (currentPitchSemitones !== 0) {
                                if ('preservesPitch' in video) video.preservesPitch = false;
                                if ('webkitPreservesPitch' in video) video.webkitPreservesPitch = false;
                                if ('mozPreservesPitch' in video) video.mozPreservesPitch = false;
                                var targetRate = currentRate * pitchFactor;
                                if (Math.abs(video.playbackRate - targetRate) > 0.01) {
                                    video.playbackRate = targetRate;
                                }
                            }
                        }
                    } catch(e) {}
                }, 250);

                function controlPlay(shouldPlay) {
                    window.isKotlinPlaying = shouldPlay;
                    if (player && typeof player.playVideo === 'function' && typeof player.pauseVideo === 'function') {
                        if (shouldPlay) {
                            player.playVideo();
                        } else {
                            player.pauseVideo();
                        }
                    }
                }

                function setPlaybackRate(rate) {
                    updateAudioPitchAndRate(rate, currentPitchSemitones);
                }

                function seekTo(seconds) {
                    if (player && typeof player.seekTo === 'function') {
                        player.seekTo(seconds, true);
                    }
                }
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    val updatedProgressHandler by rememberUpdatedState(onProgressUpdate)
    val updatedStateChangedHandler by rememberUpdatedState(onStateChanged)

    var lastEvaluatedPlayState by remember { mutableStateOf<Boolean?>(null) }
    var lastEvaluatedSeekSec by remember { mutableStateOf<Float?>(null) }
    var lastEvaluatedRate by remember { mutableFloatStateOf(1.0f) }
    var lastEvaluatedPitch by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        allowFileAccess = true
                        allowContentAccess = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        userAgentString = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                    }
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)

                    addJavascriptInterface(
                        YouTubeJSBridge(
                            onProgress = { current, duration ->
                                updatedProgressHandler(current, duration)
                            },
                            onStateChange = { playing ->
                                updatedStateChangedHandler(playing)
                            }
                        ),
                        "AndroidBridge"
                    )

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            consoleMessage?.let {
                                AppLogger.i("YouTubeConsole", "[${it.messageLevel()}] ${it.message()}")
                            }
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            AppLogger.s("YouTubeWebView", "Player HTML loaded")
                            val playCmd = if (isPlaying) "controlPlay(true);" else "controlPlay(false);"
                            view?.evaluateJavascript("$playCmd updateAudioPitchAndRate($playbackRate, $pitchSemitones);", null)
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                val errDesc = error?.description?.toString() ?: "Error"
                                AppLogger.e("YouTubeWebView", "WebView Error: $errDesc", null)
                            }
                        }
                    }

                    loadDataWithBaseURL(
                        "https://www.youtube-nocookie.com",
                        htmlContent,
                        "text/html",
                        "utf-8",
                        null
                    )
                    loadedKey = safeVideoId
                    lastEvaluatedPlayState = isPlaying
                    lastEvaluatedSeekSec = seekToSec
                    lastEvaluatedRate = playbackRate
                    lastEvaluatedPitch = pitchSemitones
                }
            },
            update = { webView ->
                if (loadedKey != safeVideoId) {
                    loadedKey = safeVideoId
                    lastEvaluatedPlayState = isPlaying
                    lastEvaluatedSeekSec = seekToSec
                    lastEvaluatedRate = playbackRate
                    lastEvaluatedPitch = pitchSemitones
                    webView.loadDataWithBaseURL(
                        "https://www.youtube-nocookie.com",
                        htmlContent,
                        "text/html",
                        "utf-8",
                        null
                    )
                } else {
                    if (lastEvaluatedPlayState != isPlaying) {
                        lastEvaluatedPlayState = isPlaying
                        val playCmd = if (isPlaying) "controlPlay(true);" else "controlPlay(false);"
                        webView.evaluateJavascript(playCmd, null)
                    }
                    if (seekToSec != null && seekToSec != lastEvaluatedSeekSec) {
                        lastEvaluatedSeekSec = seekToSec
                        webView.evaluateJavascript("seekTo($seekToSec);", null)
                    }
                    if (lastEvaluatedRate != playbackRate || lastEvaluatedPitch != pitchSemitones) {
                        lastEvaluatedRate = playbackRate
                        lastEvaluatedPitch = pitchSemitones
                        webView.evaluateJavascript("updateAudioPitchAndRate($playbackRate, $pitchSemitones);", null)
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}





