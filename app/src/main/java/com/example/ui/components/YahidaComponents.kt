package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.MediaController
import android.widget.VideoView
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.domain.LmsHelpers
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.Gold600
import com.example.ui.theme.Gold800
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.YahidaTheme
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay

private val DIRECT_VIDEO_EXT_REGEX = Regex("\\.(mp4|webm|ogg|m4v|3gp)(\\?.*)?$", RegexOption.IGNORE_CASE)
private val DRIVE_FILE_D_REGEX = Regex("drive\\.google\\.com/file/d/([\\w-]+)")
private val DRIVE_OPEN_UC_REGEX = Regex("drive\\.google\\.com/(?:open|uc)\\?(?:[^#]*&)?id=([\\w-]+)")
private val GSLIDES_REGEX = Regex("docs\\.google\\.com/presentation/d/([\\w-]+)")
private val PPT_EXT_REGEX = Regex("\\.(pptx?|odp)(\\?.*)?$", RegexOption.IGNORE_CASE)
private val VIMEO_URL_REGEX = Regex("vimeo\\.com/(?:video/)?(\\d+)")

@Composable
fun YahidaBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    fontSize: Int = 24
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Gold300, Gold500, Gold600),
                    start = Offset(0f, 0f),
                    end = Offset(140f, 140f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Gold800.copy(alpha = 0.28f))
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(2.dp)
            .border(
                width = 0.75.dp,
                color = Navy900.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Y",
            fontFamily = NewsreaderFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize.sp,
            color = Navy950
        )
    }
}

@Composable
fun AnimatedProgressRing(
    progressPct: Int,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    trackColor: Color = YahidaTheme.colors.line,
    progressColor: Color = YahidaTheme.colors.emerald,
    textColor: Color = YahidaTheme.colors.ink,
    strokeWidth: Dp = 4.dp,
    label: String? = null
) {
    val target = (progressPct.coerceIn(0, 100)) / 100f
    val animatedProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ringProgress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = label ?: "$progressPct%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun YahidaPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    val yColors = YahidaTheme.colors
    val border = when {
        highlighted -> BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(Gold300.copy(alpha = 0.72f), Gold600.copy(alpha = 0.24f))
            )
        )
        yColors.isDark -> BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(yColors.line, yColors.line.copy(alpha = 0.65f))
            )
        )
        else -> BorderStroke(width = 1.dp, color = yColors.line)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border,
        tonalElevation = if (highlighted) 3.dp else 1.dp
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (yColors.isDark) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.03f), Color.Transparent)
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "gold_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "goldBtnScale"
    )
    val gradient = if (enabled) {
        Brush.linearGradient(
            colors = listOf(Gold300, Gold500, Gold600),
            start = Offset(0f, 0f),
            end = Offset(500f, 180f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Gold500.copy(alpha = 0.4f), Gold600.copy(alpha = 0.4f))
        )
    }

    Surface(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(13.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Navy950),
                enabled = enabled,
                onClick = onClick
            )
            .testTag(testTag),
        shape = RoundedCornerShape(13.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) Color.White.copy(alpha = 0.32f) else Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                val fg = if (enabled) Navy950 else Navy950.copy(alpha = 0.58f)
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SecondaryOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    icon: ImageVector? = null,
    testTag: String = "secondary_button"
) {
    val yColors = YahidaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "secBtnScale"
    )
    val contentColor = if (isDanger) yColors.crimson else yColors.ink
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag),
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(
            1.dp,
            if (isDanger) yColors.crimson.copy(alpha = 0.35f) else yColors.line
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = yColors.surfaceElevated,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class BadgeTone { GOLD, NEUTRAL, GREEN, RED }

@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier
) {
    val yColors = YahidaTheme.colors
    val (bg, fg, border) = when (tone) {
        BadgeTone.GOLD -> Triple(yColors.goldSoft, yColors.goldInk, yColors.goldInk.copy(alpha = 0.24f))
        BadgeTone.NEUTRAL -> Triple(yColors.surfaceElevated, yColors.muted, yColors.line)
        BadgeTone.GREEN -> Triple(yColors.emeraldSoft, yColors.emerald, yColors.emerald.copy(alpha = 0.26f))
        BadgeTone.RED -> Triple(yColors.crimsonSoft, yColors.crimson, yColors.crimson.copy(alpha = 0.28f))
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, YahidaTheme.colors.line)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(YahidaTheme.colors.goldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = YahidaTheme.colors.goldInk,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = YahidaTheme.colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = YahidaTheme.colors.muted,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(Modifier.height(12.dp))
                action()
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showBanner = !isOnline || pendingCount > 0 || isSyncing
    AnimatedVisibility(
        visible = showBanner,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        val bgColor = if (!isOnline) YahidaTheme.colors.crimsonSoft else YahidaTheme.colors.goldSoft
        val fgColor = if (!isOnline) YahidaTheme.colors.crimson else YahidaTheme.colors.goldInk

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = bgColor
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (!isOnline) Icons.Rounded.CloudOff else Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = when {
                            !isOnline && pendingCount > 0 -> "Mode offline · $pendingCount perubahan menunggu sinkron"
                            !isOnline -> "Mode offline · Menampilkan data lokal Room"
                            isSyncing -> "Menyinkronkan data dengan Supabase…"
                            else -> "$pendingCount perubahan siap disinkronkan"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = fgColor
                    )
                }
                if (isOnline && !isSyncing) {
                    Text(
                        text = "Sinkronkan",
                        style = MaterialTheme.typography.labelMedium,
                        color = fgColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRetrySync)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppWebMediaPlayer(
    url: String,
    modifier: Modifier = Modifier,
    autoplay: Boolean = true
) {
    val cleanUrl = url.trim()
    val isDirectVideo = remember(cleanUrl) {
        DIRECT_VIDEO_EXT_REGEX.containsMatchIn(cleanUrl)
    }

    if (isDirectVideo) {
        NativeDirectVideoPlayer(
            url = cleanUrl,
            autoplay = autoplay,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    var loadProgress by remember(cleanUrl) { mutableIntStateOf(0) }
    var reloadNonce by remember(cleanUrl) { mutableIntStateOf(0) }
    var useSoftwareLayer by remember(cleanUrl) { mutableStateOf(isEmulatorEnvironment()) }
    var autoRetriedSoftware by remember(cleanUrl) { mutableStateOf(false) }
    var rendererCrashed by remember(cleanUrl, reloadNonce) { mutableStateOf(false) }
    var customFullscreenView by remember(cleanUrl, reloadNonce) { mutableStateOf<View?>(null) }
    var customViewCallback by remember(cleanUrl, reloadNonce) {
        mutableStateOf<WebChromeClient.CustomViewCallback?>(null)
    }

    Box(modifier = modifier.background(Color.Black)) {
        if (rendererCrashed) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = Gold300,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Pemutar web terhenti sementara",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Muat ulang pemutar atau buka langsung di aplikasi YouTube/browser.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldPrimaryButton(
                        text = "Muat Ulang",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            loadProgress = 0
                            rendererCrashed = false
                            useSoftwareLayer = true
                            reloadNonce += 1
                        },
                        testTag = "media_reload_button"
                    )
                    OutlinedButton(
                        onClick = { openExternalUrl(context, cleanUrl) },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Luar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        } else {
            key(cleanUrl, reloadNonce, useSoftwareLayer) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            val wv = this
                            setBackgroundColor(AndroidColor.BLACK)
                            setLayerType(
                                if (useSoftwareLayer) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_HARDWARE,
                                null
                            )
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                            }
                            runCatching {
                                CookieManager.getInstance().apply {
                                    setAcceptCookie(true)
                                    setAcceptThirdPartyCookies(wv, true)
                                }
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = !autoplay
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                allowContentAccess = false
                                allowFileAccess = false
                                setGeolocationEnabled(false)
                                builtInZoomControls = false
                                displayZoomControls = false
                                setSupportMultipleWindows(false)
                                javaScriptCanOpenWindowsAutomatically = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    safeBrowsingEnabled = false
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val targetUrl = request?.url?.toString().orEmpty()
                                    if (targetUrl.startsWith("intent://") || targetUrl.startsWith("vnd.youtube:")) {
                                        openExternalUrl(ctx, cleanUrl)
                                        return true
                                    }
                                    return false
                                }

                                @RequiresApi(Build.VERSION_CODES.O)
                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    // Swallow renderer termination so host app stays alive
                                    view?.let { deadView ->
                                        deadView.webChromeClient = null
                                        (deadView.parent as? ViewGroup)?.removeView(deadView)
                                        runCatching { deadView.destroy() }
                                    }
                                    customFullscreenView = null
                                    customViewCallback = null
                                    if (!useSoftwareLayer && !autoRetriedSoftware) {
                                        useSoftwareLayer = true
                                        autoRetriedSoftware = true
                                        reloadNonce += 1
                                    } else {
                                        rendererCrashed = true
                                    }
                                    return true
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }

                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    if (view == null) return
                                    customFullscreenView = view
                                    customViewCallback = callback
                                }

                                override fun onHideCustomView() {
                                    customFullscreenView = null
                                    customViewCallback?.onCustomViewHidden()
                                    customViewCallback = null
                                }
                            }
                            loadMediaIntoWebView(wv, cleanUrl, autoplay)
                            onResume()
                        }
                    },
                    onRelease = { wv ->
                        customFullscreenView = null
                        customViewCallback?.onCustomViewHidden()
                        customViewCallback = null
                        wv.webChromeClient = null
                        wv.stopLoading()
                        wv.onPause()
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        wv.removeAllViews()
                        Handler(Looper.getMainLooper()).post {
                            runCatching { wv.destroy() }
                        }
                    }
                )
            }

            if (loadProgress in 1..95) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    color = Gold500,
                    trackColor = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }

    // Fullscreen overlay when user taps YouTube's native fullscreen icon
    customFullscreenView?.let { fsView ->
        Dialog(
            onDismissRequest = {
                customFullscreenView = null
                customViewCallback?.onCustomViewHidden()
                customViewCallback = null
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NativeDirectVideoPlayer(
    url: String,
    autoplay: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasError by remember(url) { mutableStateOf(false) }

    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (hasError) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Gagal memutar video langsung",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = "Buka di Aplikasi Lain",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = { openExternalUrl(context, url) }
                )
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        val videoView = VideoView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                android.view.Gravity.CENTER
                            )
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.parse(url))
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                if (autoplay) start()
                            }
                            setOnErrorListener { _, _, _ ->
                                hasError = true
                                true
                            }
                        }
                        addView(videoView)
                    }
                },
                onRelease = { container ->
                    (container as? ViewGroup)?.let { vg ->
                        for (i in 0 until vg.childCount) {
                            (vg.getChildAt(i) as? VideoView)?.stopPlayback()
                        }
                        vg.removeAllViews()
                    }
                }
            )
        }
    }
}

private fun loadMediaIntoWebView(webView: WebView, rawUrl: String, autoplay: Boolean) {
    val u = rawUrl.trim()
    val ytId = LmsHelpers.extractYouTubeId(u)
    if (ytId != null) {
        // Use YouTube embed with explicit https://www.youtube.com baseUrl so Referer header
        // is valid and YouTube does not reject playback with Error 153 inside Android WebView.
        val autoplayParam = if (autoplay) 1 else 0
        val embedSrc =
            "https://www.youtube.com/embed/$ytId?playsinline=1&rel=0&modestbranding=1&fs=1&autoplay=$autoplayParam"
        val html = """
            <!doctype html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
              <style>
                html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden}
                iframe{position:fixed;inset:0;width:100%;height:100%;border:0}
              </style>
            </head>
            <body>
              <iframe
                src="$embedSrc"
                title="YouTube video player"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen"
                referrerpolicy="strict-origin-when-cross-origin"
                allowfullscreen>
              </iframe>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
        return
    }

    val resolved = resolveEmbedOrViewUrl(u)
    webView.loadUrl(resolved, mapOf("Referer" to "https://ofxwvgolecapzzuzxfau.supabase.co/"))
}

@Composable
fun MediaViewerDialog(
    title: String,
    url: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = YahidaTheme.colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { openExternalUrl(context, url) },
                        modifier = Modifier.testTag("media_open_external")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka di aplikasi eksternal",
                            tint = YahidaTheme.colors.goldInk
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("media_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = YahidaTheme.colors.ink
                        )
                    }
                }
                InAppWebMediaPlayer(
                    url = url,
                    autoplay = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
fun PremiumAudioPlayer(
    url: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedUrl = remember(url) { resolveDirectAudioUrl(url) }
    var reloadNonce by remember(resolvedUrl) { mutableIntStateOf(0) }
    var isPrepared by remember(resolvedUrl, reloadNonce) { mutableStateOf(false) }
    var isPlaying by remember(resolvedUrl, reloadNonce) { mutableStateOf(false) }
    var hasError by remember(resolvedUrl, reloadNonce) { mutableStateOf(false) }
    var durationMs by remember(resolvedUrl, reloadNonce) { mutableLongStateOf(0L) }
    var positionMs by remember(resolvedUrl, reloadNonce) { mutableLongStateOf(0L) }
    var playbackSpeed by remember(resolvedUrl) { mutableFloatStateOf(1.0f) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(resolvedUrl, reloadNonce) {
        val player = MediaPlayer()
        mediaPlayerRef = player
        isPrepared = false
        isPlaying = false
        hasError = false
        positionMs = 0L
        durationMs = 0L

        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setDataSource(resolvedUrl)
            player.setOnPreparedListener { mp ->
                isPrepared = true
                durationMs = mp.duration.toLong().coerceAtLeast(0L)
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && playbackSpeed != 1.0f) {
                        mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                    }
                }
            }
            player.setOnCompletionListener { mp ->
                isPlaying = false
                positionMs = 0L
                runCatching { mp.seekTo(0) }
            }
            player.setOnErrorListener { _, _, _ ->
                hasError = true
                isPlaying = false
                isPrepared = false
                true
            }
            player.prepareAsync()
        }.onFailure {
            hasError = true
        }

        onDispose {
            mediaPlayerRef = null
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
    }

    LaunchedEffect(isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            mediaPlayerRef?.let { mp ->
                runCatching {
                    positionMs = mp.currentPosition.toLong().coerceAtLeast(0L)
                }
            }
            delay(200L)
        }
    }

    val wavePhase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "audioWave")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        )
        phase
    } else {
        0f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("premium_audio_player"),
        shape = RoundedCornerShape(20.dp),
        color = Navy950,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(Gold300.copy(alpha = 0.5f), Gold600.copy(alpha = 0.16f))
            )
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(Navy950, Navy900, Navy800),
                        start = Offset(0f, 0f),
                        end = Offset(800f, 500f)
                    )
                )
                .padding(18.dp)
        ) {
            if (hasError) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Audio tidak dapat diputar langsung",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Coba muat ulang atau buka tautan audio di aplikasi pemutar bawaan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB4C1D4),
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoldPrimaryButton(
                            text = "Coba Lagi",
                            icon = Icons.Rounded.Refresh,
                            onClick = { reloadNonce += 1 },
                            testTag = "audio_retry_button"
                        )
                        OutlinedButton(
                            onClick = { openExternalUrl(context, url) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Buka Luar", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(Gold300, Gold600))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Audio materi",
                                tint = Navy900,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title.ifBlank { "Audio Pembelajaran" },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    !isPrepared -> "Menyiapkan studio audio…"
                                    isPlaying -> "Sedang diputar · ${formatAudioTime(positionMs)}"
                                    else -> "Audio siap · ${formatAudioTime(durationMs)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Gold300.copy(alpha = 0.85f)
                            )
                        }
                        // Speed control pill
                        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = isPrepared) {
                                    val curIdx = speeds.indexOfFirst { abs(it - playbackSpeed) < 0.05f }
                                    val nextSpeed = speeds[(curIdx + 1) % speeds.size]
                                    playbackSpeed = nextSpeed
                                    mediaPlayerRef?.let { mp ->
                                        runCatching {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                val wasPlaying = mp.isPlaying
                                                mp.playbackParams = mp.playbackParams.setSpeed(nextSpeed)
                                                if (!wasPlaying && mp.isPlaying) mp.pause()
                                            }
                                        }
                                    }
                                }
                                .testTag("audio_speed_button"),
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, Gold300.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}.0x" else "${playbackSpeed}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = Gold300,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Dynamic waveform equalizer visualization
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    ) {
                        val barCount = 30
                        val spacing = size.width / barCount
                        val barWidth = (spacing * 0.48f).coerceAtLeast(3.dp.toPx())
                        val maxH = size.height
                        val progressRatio = if (durationMs > 0L) {
                            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        for (i in 0 until barCount) {
                            val normIdx = i.toFloat() / barCount
                            val baseAmp = 0.28f + 0.35f * abs(sin(i * 0.65f))
                            val liveAmp = if (isPlaying) {
                                (baseAmp + 0.36f * abs(sin(wavePhase + i * 0.55f))).coerceIn(0.18f, 1f)
                            } else {
                                baseAmp
                            }
                            val h = maxH * liveAmp
                            val x = i * spacing + (spacing - barWidth) / 2f
                            val y = (maxH - h) / 2f
                            val played = normIdx <= progressRatio
                            drawRoundRect(
                                color = if (played) Gold400 else Color.White.copy(alpha = 0.22f),
                                topLeft = Offset(x, y),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }
                    }

                    // Scrub slider + timestamps
                    Column {
                        val maxRange = durationMs.coerceAtLeast(1L).toFloat()
                        Slider(
                            value = positionMs.coerceIn(0L, maxRange.toLong()).toFloat(),
                            onValueChange = { target ->
                                if (isPrepared) {
                                    positionMs = target.toLong()
                                    runCatching { mediaPlayerRef?.seekTo(target.toInt()) }
                                }
                            },
                            valueRange = 0f..maxRange,
                            enabled = isPrepared,
                            colors = SliderDefaults.colors(
                                thumbColor = Gold300,
                                activeTrackColor = Gold500,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_seek_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatAudioTime(positionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC5D0E0)
                            )
                            Text(
                                text = formatAudioTime(durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC5D0E0)
                            )
                        }
                    }

                    // Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isPrepared) {
                                    val target = (positionMs - 10_000L).coerceAtLeast(0L)
                                    positionMs = target
                                    runCatching { mediaPlayerRef?.seekTo(target.toInt()) }
                                }
                            },
                            enabled = isPrepared,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("audio_replay_10")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "Mundur 10 detik",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Gold300, Gold500)))
                                .clickable(enabled = isPrepared) {
                                    mediaPlayerRef?.let { mp ->
                                        runCatching {
                                            if (mp.isPlaying) {
                                                mp.pause()
                                                isPlaying = false
                                            } else {
                                                mp.start()
                                                isPlaying = true
                                            }
                                        }
                                    }
                                }
                                .testTag("audio_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!isPrepared) {
                                CircularProgressIndicator(
                                    color = Navy900,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Jeda audio" else "Putar audio",
                                    tint = Navy900,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (isPrepared) {
                                    val target = (positionMs + 10_000L).coerceAtMost(durationMs)
                                    positionMs = target
                                    runCatching { mediaPlayerRef?.seekTo(target.toInt()) }
                                }
                            },
                            enabled = isPrepared,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("audio_forward_10")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "Maju 10 detik",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        IconButton(
                            onClick = { openExternalUrl(context, url) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("audio_open_external")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Buka tautan audio eksternal",
                                tint = Gold300,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZoomableImageDialog(
    title: String,
    url: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resolved = remember(url) { resolveDirectImageUrl(url) }
    var scale by remember(resolved) { mutableFloatStateOf(1f) }
    var offset by remember(resolved) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Navy950
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy900.copy(alpha = 0.92f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Cubit untuk perbesar (${(scale * 100).toInt()}%) · Ketuk 2x reset",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300
                        )
                    }
                    IconButton(
                        onClick = { openExternalUrl(context, url) },
                        modifier = Modifier.testTag("image_open_external")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka gambar di browser",
                            tint = Gold300
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("image_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup penampil gambar",
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(resolved) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.05f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.2f
                                    }
                                }
                            )
                        }
                        .pointerInput(resolved) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                offset = if (nextScale <= 1.01f) {
                                    Offset.Zero
                                } else {
                                    Offset(
                                        x = (offset.x + pan.x).coerceIn(-650f, 650f),
                                        y = (offset.y + pan.y).coerceIn(-850f, 850f)
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = resolved,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        loading = {
                            CircularProgressIndicator(color = Gold400)
                        },
                        error = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = Gold300,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Gambar gagal dimuat",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                GoldPrimaryButton(
                                    text = "Buka di Browser",
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    onClick = { openExternalUrl(context, url) }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }
            }
        }
    }
}

private fun formatAudioTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}

fun resolveDirectImageUrl(rawUrl: String): String {
    val u = rawUrl.trim()
    val driveId = extractGoogleDriveFileId(u)
    return if (driveId != null) {
        "https://drive.google.com/uc?export=view&id=$driveId"
    } else u
}

fun resolveDirectAudioUrl(rawUrl: String): String {
    val u = rawUrl.trim()
    val driveId = extractGoogleDriveFileId(u)
    return if (driveId != null) {
        "https://drive.google.com/uc?export=download&id=$driveId"
    } else u
}

private fun extractGoogleDriveFileId(url: String): String? {
    DRIVE_FILE_D_REGEX.find(url)?.let { return it.groupValues[1] }
    DRIVE_OPEN_UC_REGEX.find(url)?.let { return it.groupValues[1] }
    return null
}

fun resolveEmbedOrViewUrl(rawUrl: String): String {
    val u = rawUrl.trim()
    val ytId = LmsHelpers.extractYouTubeId(u)
    if (ytId != null) {
        return "https://www.youtube.com/embed/$ytId?rel=0&playsinline=1"
    }
    // Google Slides -> embed view
    GSLIDES_REGEX.find(u)?.let { match ->
        return "https://docs.google.com/presentation/d/${match.groupValues[1]}/embed?start=false&loop=false&delayms=3000"
    }
    // Canva design -> embed view
    if (u.contains("canva.com/design/", ignoreCase = true) && !u.contains("embed", ignoreCase = true)) {
        val base = u.substringBefore("?").trimEnd('/')
        val viewBase = if (base.endsWith("/view") || base.endsWith("/edit")) {
            base.removeSuffix("/edit")
        } else {
            "$base/view"
        }
        return "$viewBase?embed"
    }
    // PowerPoint / Office files (.pptx, .ppt, .odp) -> Office Online embed viewer
    if (PPT_EXT_REGEX.containsMatchIn(u) &&
        !u.contains("view.officeapps.live.com", ignoreCase = true)
    ) {
        return "https://view.officeapps.live.com/op/embed.aspx?src=${Uri.encode(u)}"
    }
    val driveId = extractGoogleDriveFileId(u)
    if (driveId != null) {
        return "https://drive.google.com/file/d/$driveId/preview"
    }
    val vimeoMatch = VIMEO_URL_REGEX.find(u)
    if (vimeoMatch != null) {
        return "https://player.vimeo.com/video/${vimeoMatch.groupValues[1]}"
    }
    if (u.endsWith(".pdf", ignoreCase = true) && !u.contains("docs.google.com")) {
        return "https://docs.google.com/gview?embedded=true&url=${Uri.encode(u)}"
    }
    return u
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()))
        context.startActivity(intent)
    }
}

fun shareCsvText(context: Context, title: String, csvContent: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, csvContent)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan / Simpan CSV"))
    }
}

private fun isEmulatorEnvironment(): Boolean {
    return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
        Build.FINGERPRINT.startsWith("generic") ||
        Build.FINGERPRINT.startsWith("unknown") ||
        Build.HARDWARE.contains("goldfish") ||
        Build.HARDWARE.contains("ranchu") ||
        Build.MODEL.contains("google_sdk") ||
        Build.MODEL.contains("Emulator") ||
        Build.MODEL.contains("Android SDK built for") ||
        Build.MANUFACTURER.contains("Genymotion") ||
        Build.PRODUCT.contains("sdk") ||
        Build.PRODUCT.contains("emulator") ||
        Build.PRODUCT.contains("simulator")
}

@Composable
fun VideoAttachmentCard(
    title: String,
    url: String,
    isFullscreenOpen: Boolean,
    onOpenFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "task_video"
) {
    val context = LocalContext.current
    val yColors = YahidaTheme.colors
    val ytId = remember(url) { LmsHelpers.extractYouTubeId(url) }
    val sourceLabel = remember(url, ytId) {
        when {
            ytId != null -> "YouTube"
            url.contains("vimeo.com", ignoreCase = true) -> "Vimeo"
            url.contains("drive.google.com", ignoreCase = true) -> "Google Drive"
            else -> "Video"
        }
    }
    var playInline by remember(url) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (!playInline) {
                        Modifier.clickable { playInline = true }
                    } else {
                        Modifier
                    }
                )
                .testTag("${testTagPrefix}_card"),
            shape = RoundedCornerShape(14.dp),
            color = Navy900,
            border = BorderStroke(1.dp, yColors.line)
        ) {
            if (playInline && !isFullscreenOpen) {
                InAppWebMediaPlayer(
                    url = url,
                    autoplay = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (ytId != null) {
                        SubcomposeAsyncImage(
                            model = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                            contentDescription = "Pratinjau video $title",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.78f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Navy950, Navy800),
                                        start = Offset.Zero,
                                        end = Offset(600f, 400f)
                                    )
                                )
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = sourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.76f),
                        border = BorderStroke(1.dp, Gold300.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Putar video",
                                tint = Gold300
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Putar Video",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SecondaryOutlineButton(
                text = "Layar penuh",
                icon = Icons.Rounded.Fullscreen,
                onClick = {
                    playInline = false
                    onOpenFullscreen()
                },
                modifier = Modifier.weight(1f),
                testTag = "${testTagPrefix}_fullscreen"
            )
            SecondaryOutlineButton(
                text = "Buka Luar",
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                onClick = { openExternalUrl(context, url) },
                modifier = Modifier.weight(1f),
                testTag = "${testTagPrefix}_external"
            )
        }
    }
}

@Composable
fun TaskMediaAttachmentsBlock(
    rawText: String,
    titlePrefix: String,
    isFullscreenOpen: Boolean,
    onOpenFullscreenMedia: (title: String, url: String) -> Unit,
    onOpenZoomImage: (title: String, url: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val yColors = YahidaTheme.colors
    val extracted = remember(rawText) { LmsHelpers.extractMediaFromText(rawText) }

    if (!extracted.hasAnyMedia) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        extracted.videoUrls.forEachIndexed { idx, videoUrl ->
            val videoTitle = if (extracted.videoUrls.size > 1) {
                "$titlePrefix · Video ${idx + 1}"
            } else {
                "$titlePrefix · Video"
            }
            VideoAttachmentCard(
                title = videoTitle,
                url = videoUrl,
                isFullscreenOpen = isFullscreenOpen,
                onOpenFullscreen = { onOpenFullscreenMedia(videoTitle, videoUrl) },
                testTagPrefix = "task_video_$idx"
            )
        }

        extracted.imageUrls.forEachIndexed { idx, imgUrl ->
            val resolvedImg = remember(imgUrl) { resolveDirectImageUrl(imgUrl) }
            val imgTitle = if (extracted.imageUrls.size > 1) "$titlePrefix · Gambar ${idx + 1}" else "$titlePrefix · Gambar"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = yColors.surfaceElevated,
                border = BorderStroke(1.dp, yColors.line),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenZoomImage(imgTitle, imgUrl) }
                    .testTag("task_image_$idx")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 180.dp)
                ) {
                    SubcomposeAsyncImage(
                        model = resolvedImg,
                        contentDescription = imgTitle,
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Gold400, modifier = Modifier.size(24.dp))
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Perbesar",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        extracted.audioUrls.forEachIndexed { idx, audioUrl ->
            PremiumAudioPlayer(
                url = audioUrl,
                title = if (extracted.audioUrls.size > 1) "$titlePrefix · Audio ${idx + 1}" else "$titlePrefix · Audio"
            )
        }

        extracted.otherUrls.forEachIndexed { idx, linkUrl ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = yColors.surfaceElevated,
                border = BorderStroke(1.dp, yColors.line),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenFullscreenMedia(titlePrefix, linkUrl) }
                    .testTag("task_link_$idx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = yColors.goldInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buka tautan di aplikasi",
                            style = MaterialTheme.typography.labelLarge,
                            color = yColors.ink
                        )
                        Text(
                            text = linkUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { openExternalUrl(context, linkUrl) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka di browser",
                            tint = yColors.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun YahidaActiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val yColors = YahidaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val density = LocalDensity.current

    val trackColor by animateColorAsState(
        targetValue = if (checked) yColors.emerald else yColors.surfaceElevated,
        animationSpec = tween(durationMillis = 150),
        label = "activeSwitchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) yColors.emerald else yColors.muted.copy(alpha = 0.45f),
        animationSpec = tween(durationMillis = 150),
        label = "activeSwitchBorder"
    )
    val targetOffsetPx = with(density) { (if (checked) 22.dp else 3.dp).toPx() }
    val thumbOffsetPx by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "activeSwitchThumbPx"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1.0f else 0.91f,
        animationSpec = spring(
            dampingRatio = 0.8f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "activeSwitchThumbScale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics {
                stateDescription = if (checked) "Aktif" else "Nonaktif"
            }
            .clip(CircleShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = false, radius = 24.dp),
                onValueChange = onCheckedChange
            )
            .alpha(if (enabled) 1f else 0.55f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.2.dp, borderColor, CircleShape),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = thumbOffsetPx
                        scaleX = thumbScale
                        scaleY = thumbScale
                    }
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color.White else yColors.muted.copy(alpha = 0.9f))
                    .border(
                        width = 0.5.dp,
                        color = if (checked) Color.White.copy(alpha = 0.7f) else Color.Transparent,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
fun YahidaCompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val yColors = YahidaTheme.colors
    Surface(
        modifier = modifier
            .height(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, yColors.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari",
                tint = yColors.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = yColors.ink),
                    cursorBrush = SolidColor(yColors.goldInk),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus pencarian",
                        tint = yColors.muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}
