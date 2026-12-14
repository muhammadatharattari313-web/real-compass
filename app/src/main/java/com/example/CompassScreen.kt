package com.example

import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.widget.Button as AndroidButton
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.AmberAlertContainer
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.GlassCardBase
import com.example.ui.theme.GlassCardBorder
import com.example.ui.theme.GlassCardBorderBright
import com.example.ui.theme.GlassCardGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueBright
import com.example.ui.theme.NeonBlueDeep
import com.example.ui.theme.NeonBlueGlow
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SubtleSlate
import com.example.ui.theme.TacticalRed
import com.example.ui.theme.TacticalRedContainer
import com.example.ui.theme.TrueBlack
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow

private const val ADMOB_ADAPTIVE_BANNER_AD_UNIT_ID = "ca-app-pub-3361368152148002/5270989925"
private const val ADMOB_NATIVE_AD_UNIT_ID = "ca-app-pub-3361368152148002/5925596049"

private enum class CompassTab {
    COMPASS,
    ABOUT,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassScreen(
    state: CompassUiState,
    azimuthProvider: () -> Float,
    hapticCues: SharedFlow<HapticCue>,
    onToggleHaptics: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRefreshLocation: () -> Unit,
    onDismissCalibrationBanner: () -> Unit,
    modifier: Modifier = Modifier,
    adsInitialized: Boolean = true,
) {
    val view = LocalView.current
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(CompassTab.COMPASS) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showCalibrationSheet by rememberSaveable { mutableStateOf(false) }
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }

    LaunchedEffect(context, adsInitialized) {
        if (!adsInitialized) return@LaunchedEffect
        delay(600L)
        val adLoader = AdLoader.Builder(context, ADMOB_NATIVE_AD_UNIT_ID)
            .forNativeAd { loadedAd ->
                nativeAd?.destroy()
                nativeAd = loadedAd
            }
            .withAdListener(object : AdListener() {})
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build(),
            )
            .build()

        runCatching {
            adLoader.loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            nativeAd?.destroy()
            nativeAd = null
        }
    }

    LaunchedEffect(hapticCues, state.hapticsEnabled) {
        hapticCues.collect { cue ->
            if (state.hapticsEnabled) {
                val constant = when (cue) {
                    HapticCue.CARDINAL -> HapticFeedbackConstants.CONTEXT_CLICK
                    HapticCue.STEP_15 -> HapticFeedbackConstants.CLOCK_TICK
                }
                view.performHapticFeedback(constant)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompassTopBar(
                gpsStatus = state.gpsStatus,
                onOpenSettings = { showSettingsSheet = true },
                onLocationClick = {
                    if (state.gpsStatus == GpsStatus.PERMISSION_REQUIRED) {
                        onRequestLocationPermission()
                    } else {
                        onRefreshLocation()
                    }
                },
            )

            AlertBannerStack(
                state = state,
                onOpenCalibration = { showCalibrationSheet = true },
                onDismissCalibration = onDismissCalibrationBanner,
                onRequestLocationPermission = onRequestLocationPermission,
                onRefreshLocation = onRefreshLocation,
            )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Crossfade(
                        targetState = selectedTab,
                        animationSpec = tween(durationMillis = 160),
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            CompassTab.COMPASS -> {
                                CompassMainContent(
                                    state = state,
                                    azimuthProvider = azimuthProvider,
                                    onRequestLocationPermission = onRequestLocationPermission,
                                )
                            }

                            CompassTab.ABOUT -> {
                                AboutDiagnosticsContent(
                                    state = state,
                                    nativeAd = nativeAd,
                                    onOpenCalibration = { showCalibrationSheet = true },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GlassBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Dedicated bottom space for AdMob Adaptive Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassCardBase.copy(alpha = 0.85f))
                        .border(
                            width = 1.dp,
                            color = GlassCardBorder.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AdaptiveAdMobBanner(
                        adUnitId = ADMOB_ADAPTIVE_BANNER_AD_UNIT_ID,
                        adsInitialized = adsInitialized,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admob_adaptive_banner"),
                    )
                }
            }
        }

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = GlassCardBase,
            contentColor = CrispWhite,
        ) {
            SettingsBottomSheetContent(
                hapticsEnabled = state.hapticsEnabled,
                hasCompassHardware = state.hasCompassHardware,
                onToggleHaptics = onToggleHaptics,
                onOpenCalibration = {
                    showSettingsSheet = false
                    showCalibrationSheet = true
                },
                onDismiss = { showSettingsSheet = false },
            )
        }
    }

    if (showCalibrationSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCalibrationSheet = false },
            sheetState = sheetState,
            containerColor = GlassCardBase,
            contentColor = CrispWhite,
        ) {
            CalibrationBottomSheetContent(
                accuracy = state.sensorAccuracy,
                onDismiss = { showCalibrationSheet = false },
            )
        }
    }
}

@Composable
private fun CompassTopBar(
    gpsStatus: GpsStatus,
    onOpenSettings: () -> Unit,
    onLocationClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCircleIconButton(
            icon = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.settings_cd),
            iconTint = CrispWhite,
            statusDotColor = null,
            onClick = onOpenSettings,
            modifier = Modifier.testTag("settings_button"),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("app_header_title"),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(NeonBlue.copy(alpha = 0.45f), GlassCardBase),
                        ),
                        shape = CircleShape,
                    )
                    .border(
                        width = 1.5.dp,
                        color = NeonBlue,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_explore),
                    contentDescription = null,
                    tint = NeonBlueBright,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                ),
                color = CrispWhite,
            )
        }

        val (locationTint, dotColor) = when (gpsStatus) {
            GpsStatus.LOCKED -> CrispWhite to SignalEmerald
            GpsStatus.SEARCHING -> NeonBlueBright to NeonBlueBright
            GpsStatus.PERMISSION_REQUIRED, GpsStatus.UNAVAILABLE -> MutedSilver to AmberAlert
        }
        GlassCircleIconButton(
            icon = Icons.Rounded.LocationOn,
            contentDescription = stringResource(R.string.location_cd),
            iconTint = locationTint,
            statusDotColor = dotColor,
            onClick = onLocationClick,
            modifier = Modifier.testTag("location_button"),
        )
    }
}

@Composable
private fun GlassCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    statusDotColor: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(GlassCardGlow.copy(alpha = 0.6f), GlassCardBase),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlassCardBorderBright.copy(alpha = 0.55f),
                        GlassCardBorder.copy(alpha = 0.3f),
                    ),
                ),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        if (statusDotColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
                    .size(7.dp)
                    .background(statusDotColor, CircleShape)
                    .border(1.dp, TrueBlack, CircleShape),
            )
        }
    }
}

@Composable
private fun CompassMainContent(
    state: CompassUiState,
    azimuthProvider: () -> Float,
    onRequestLocationPermission: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val isWideLayout = maxWidth > maxHeight && maxWidth >= 580.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    val dialSize = minOf(maxWidth, maxHeight) * 0.94f
                    NeonCompassDial(
                        azimuthProvider = azimuthProvider,
                        isInterference = state.isMagneticInterference,
                        modifier = Modifier
                            .size(dialSize)
                            .testTag("compass_dial"),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DirectionAccuracyGlassCard(
                        azimuthDegrees = state.azimuthDegrees,
                        cardinalDirection = state.cardinalDirection,
                        estimatedErrorDegrees = state.estimatedErrorDegrees,
                        isInterference = state.isMagneticInterference,
                    )
                    TelemetryRow(
                        state = state,
                        onRequestLocationPermission = onRequestLocationPermission,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Always enforce a strict 1:1 square constrained by the smaller dimension
                    val dialSize = minOf(maxWidth, maxHeight) * 0.95f
                    NeonCompassDial(
                        azimuthProvider = azimuthProvider,
                        isInterference = state.isMagneticInterference,
                        modifier = Modifier
                            .size(dialSize)
                            .testTag("compass_dial"),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DirectionAccuracyGlassCard(
                        azimuthDegrees = state.azimuthDegrees,
                        cardinalDirection = state.cardinalDirection,
                        estimatedErrorDegrees = state.estimatedErrorDegrees,
                        isInterference = state.isMagneticInterference,
                    )
                    TelemetryRow(
                        state = state,
                        onRequestLocationPermission = onRequestLocationPermission,
                    )
                }
            }
        }
    }
}

private data class DialTickLine(
    val start: Offset,
    val end: Offset,
    val color: Color,
    val strokeWidthPx: Float,
)

private data class CardinalTextSlot(
    val center: Offset,
    val layoutResult: TextLayoutResult,
)

@Composable
fun NeonCompassDial(
    azimuthProvider: () -> Float,
    isInterference: Boolean,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val ringBlue = if (isInterference) TacticalRed else NeonBlue
    val ringGlow = if (isInterference) TacticalRed else NeonBlueBright
    val northLight = if (isInterference) Color(0xFFFF6B60) else NeonBlueBright
    val northDark = if (isInterference) TacticalRed else NeonBlueDeep

    Box(
        modifier = modifier.drawWithCache {
            val halfMin = size.minDimension / 2f
            val marginPx = (halfMin * 0.11f).coerceIn(14.dp.toPx(), 24.dp.toPx())
            val outerRadius = (halfMin - marginPx).coerceAtLeast(24f)
            val center = Offset(size.width / 2f, size.height / 2f + marginPx * 0.18f)

            val tickOuterRadius = outerRadius * 0.935f
            val cardinalRadius = outerRadius * 0.675f
            val innerReticleRadius = outerRadius * 0.44f

            val auraRadius = outerRadius + marginPx * 0.85f
            val auraBrush = Brush.radialGradient(
                colors = listOf(
                    ringBlue.copy(alpha = 0.24f),
                    ringBlue.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = center,
                radius = auraRadius,
            )

            val outerStrokeWidth = (outerRadius * 0.045f).coerceIn(4.dp.toPx(), 7.dp.toPx())
            val innerRingStrokeWidth = 2.6.dp.toPx()
            val ringSweepBrush = Brush.sweepGradient(
                colors = listOf(ringGlow, ringBlue, NeonBlueDeep, ringBlue, ringGlow),
                center = center,
            )

            val pointerHeight = (marginPx * 0.72f).coerceIn(8.dp.toPx(), 14.dp.toPx())
            val pointerHalfW = pointerHeight * 0.78f
            val pointerBaseY = center.y - outerRadius - 2.dp.toPx()
            val pointerTipY = pointerBaseY - pointerHeight
            val lubberPath = Path().apply {
                moveTo(center.x, pointerTipY)
                lineTo(center.x - pointerHalfW, pointerBaseY)
                lineTo(center.x + pointerHalfW, pointerBaseY)
                close()
            }

            // Precompute all 180 tick lines once per layout size
            val cardinalLen = (outerRadius * 0.135f).coerceIn(12.dp.toPx(), 20.dp.toPx())
            val major30Len = (outerRadius * 0.105f).coerceIn(9.dp.toPx(), 15.dp.toPx())
            val minorLen = (outerRadius * 0.06f).coerceIn(5.dp.toPx(), 8.5.dp.toPx())
            val cardinalStrokePx = 2.8.dp.toPx()
            val major30StrokePx = 2.2.dp.toPx()
            val minorStrokePx = 1.0.dp.toPx()

            val tickLines = buildList(180) {
                for (deg in 0 until 360 step 2) {
                    val angleRad = (deg - 90) * PI / 180.0
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val isCardinal = deg % 90 == 0
                    val isMajor30 = deg % 30 == 0
                    val tickLength = when {
                        isCardinal -> cardinalLen
                        isMajor30 -> major30Len
                        else -> minorLen
                    }
                    val strokePx = when {
                        isCardinal -> cardinalStrokePx
                        isMajor30 -> major30StrokePx
                        else -> minorStrokePx
                    }
                    val tickColor = when {
                        isCardinal -> CrispWhite
                        isMajor30 -> CrispWhite.copy(alpha = 0.92f)
                        else -> MutedSilver.copy(alpha = 0.56f)
                    }
                    add(
                        DialTickLine(
                            start = Offset(
                                x = center.x + tickOuterRadius * cosA,
                                y = center.y + tickOuterRadius * sinA,
                            ),
                            end = Offset(
                                x = center.x + (tickOuterRadius - tickLength) * cosA,
                                y = center.y + (tickOuterRadius - tickLength) * sinA,
                            ),
                            color = tickColor,
                            strokeWidthPx = strokePx,
                        ),
                    )
                }
            }

            // Pre-measure cardinal labels once per layout size / interference state
            val cardinalFontSp = ((outerRadius / density) * 0.165f).coerceIn(17f, 25f).sp
            val cardinalSlots = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W").map { (deg, label) ->
                val angleRad = (deg - 90) * PI / 180.0
                val pos = Offset(
                    x = center.x + cardinalRadius * cos(angleRad).toFloat(),
                    y = center.y + cardinalRadius * sin(angleRad).toFloat(),
                )
                val layoutResult = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = cardinalFontSp,
                        color = if (deg == 0) ringBlue else CrispWhite,
                    ),
                )
                CardinalTextSlot(center = pos, layoutResult = layoutResult)
            }

            // Precompute inner star & 3D needle paths once
            val starOuterTip = innerReticleRadius * 0.86f
            val starInnerOffset = innerReticleRadius * 0.17f
            val backgroundStarPath = Path().apply {
                moveTo(center.x, center.y - starOuterTip)
                lineTo(center.x + starInnerOffset, center.y - starInnerOffset)
                lineTo(center.x + starOuterTip, center.y)
                lineTo(center.x + starInnerOffset, center.y + starInnerOffset)
                lineTo(center.x, center.y + starOuterTip)
                lineTo(center.x - starInnerOffset, center.y + starInnerOffset)
                lineTo(center.x - starOuterTip, center.y)
                lineTo(center.x - starInnerOffset, center.y - starInnerOffset)
                close()
            }

            val pivotAmbientRadius = innerReticleRadius * 0.55f
            val pivotAmbientBrush = Brush.radialGradient(
                colors = listOf(ringBlue.copy(alpha = 0.18f), Color.Transparent),
                center = center,
                radius = pivotAmbientRadius,
            )

            val needleLength = innerReticleRadius * 0.90f
            val needleHalfWidth = (outerRadius * 0.082f).coerceIn(8.dp.toPx(), 12.dp.toPx())
            val northTip = Offset(center.x, center.y - needleLength)
            val southTip = Offset(center.x, center.y + needleLength)
            val leftWing = Offset(center.x - needleHalfWidth, center.y)
            val rightWing = Offset(center.x + needleHalfWidth, center.y)

            val northLeftPath = Path().apply {
                moveTo(northTip.x, northTip.y)
                lineTo(leftWing.x, leftWing.y)
                lineTo(center.x, center.y)
                close()
            }
            val northRightPath = Path().apply {
                moveTo(northTip.x, northTip.y)
                lineTo(rightWing.x, rightWing.y)
                lineTo(center.x, center.y)
                close()
            }
            val southLeftPath = Path().apply {
                moveTo(southTip.x, southTip.y)
                lineTo(leftWing.x, leftWing.y)
                lineTo(center.x, center.y)
                close()
            }
            val southRightPath = Path().apply {
                moveTo(southTip.x, southTip.y)
                lineTo(rightWing.x, rightWing.y)
                lineTo(center.x, center.y)
                close()
            }

            val pivotRadius = (needleHalfWidth * 0.85f).coerceIn(7.dp.toPx(), 10.dp.toPx())
            val pivotMetalBrush = Brush.linearGradient(
                colors = listOf(CrispWhite, Color(0xFF7B8796), CrispWhite),
                start = Offset(center.x - pivotRadius, center.y - pivotRadius),
                end = Offset(center.x + pivotRadius, center.y + pivotRadius),
            )

            val reticleStroke = Stroke(width = 1.dp.toPx())
            val outerGlowStroke = Stroke(width = outerStrokeWidth)
            val innerRingStroke = Stroke(width = innerRingStrokeWidth)
            val pivotBorderStroke = Stroke(width = 1.4.dp.toPx())
            val pivotRimRadius = pivotRadius + 2.dp.toPx()

            onDrawBehind {
                val azimuthDegrees = azimuthProvider()

                drawCircle(brush = auraBrush, radius = auraRadius, center = center)
                drawCircle(color = Color(0xFF03060C), radius = outerRadius, center = center)
                drawCircle(
                    color = ringBlue.copy(alpha = 0.34f),
                    radius = outerRadius,
                    center = center,
                    style = outerGlowStroke,
                )
                drawCircle(
                    brush = ringSweepBrush,
                    radius = outerRadius,
                    center = center,
                    style = innerRingStroke,
                )
                drawPath(path = lubberPath, color = ringBlue)

                rotate(degrees = -azimuthDegrees, pivot = center) {
                    for (i in tickLines.indices) {
                        val tick = tickLines[i]
                        drawLine(
                            color = tick.color,
                            start = tick.start,
                            end = tick.end,
                            strokeWidth = tick.strokeWidthPx,
                            cap = StrokeCap.Round,
                        )
                    }

                    for (i in cardinalSlots.indices) {
                        val slot = cardinalSlots[i]
                        rotate(degrees = azimuthDegrees, pivot = slot.center) {
                            drawText(
                                textLayoutResult = slot.layoutResult,
                                topLeft = Offset(
                                    x = slot.center.x - slot.layoutResult.size.width / 2f,
                                    y = slot.center.y - slot.layoutResult.size.height / 2f,
                                ),
                            )
                        }
                    }

                    drawCircle(
                        color = Color(0xFF1A293F),
                        radius = innerReticleRadius,
                        center = center,
                        style = reticleStroke,
                    )
                    drawPath(path = backgroundStarPath, color = Color(0xFF0E1724))
                    drawCircle(brush = pivotAmbientBrush, radius = pivotAmbientRadius, center = center)

                    drawPath(path = northLeftPath, color = northLight)
                    drawPath(path = northRightPath, color = northDark)
                    drawPath(path = southLeftPath, color = CrispWhite)
                    drawPath(path = southRightPath, color = Color(0xFFAEB9C7))

                    drawCircle(color = Color(0xFF0A1220), radius = pivotRimRadius, center = center)
                    drawCircle(brush = pivotMetalBrush, radius = pivotRadius, center = center)
                    drawCircle(
                        color = Color(0xFF283240),
                        radius = pivotRadius,
                        center = center,
                        style = pivotBorderStroke,
                    )
                }
            }
        },
    )
}

@Composable
private fun DirectionAccuracyGlassCard(
    azimuthDegrees: Float,
    cardinalDirection: String,
    estimatedErrorDegrees: Int,
    isInterference: Boolean,
) {
    val displayDeg = (azimuthDegrees.roundToInt() % 360 + 360) % 360

    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("heading_readout"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1.25f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_near_me),
                        contentDescription = null,
                        tint = NeonBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.direction_label),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                        color = MutedSilver,
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = String.format(Locale.US, "%d°", displayDeg),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isInterference) TacticalRed else CrispWhite,
                    )
                    Text(
                        text = cardinalDirection,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isInterference) TacticalRed else NeonBlue,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(1.dp)
                    .height(58.dp)
                    .background(GlassCardBorder.copy(alpha = 0.65f)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_my_location),
                        contentDescription = null,
                        tint = NeonBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.accuracy_label),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                        color = MutedSilver,
                    )
                }

                Text(
                    text = "±${estimatedErrorDegrees}°",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isInterference) AmberAlert else CrispWhite,
                )
            }
        }
    }
}

@Composable
private fun TelemetryRow(
    state: CompassUiState,
    onRequestLocationPermission: () -> Unit,
) {
    val needsPermission = state.gpsStatus == GpsStatus.PERMISSION_REQUIRED
    val isSearching = state.gpsStatus == GpsStatus.SEARCHING
    val clickAction: (() -> Unit)? = if (needsPermission) onRequestLocationPermission else null

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val altText = state.altitudeMeters?.let {
            String.format(Locale.US, "%.0f m", it)
        } ?: when {
            needsPermission -> "Tap GPS"
            isSearching -> "Locating…"
            else -> "-- m"
        }

        val latText = state.latitude?.let {
            CompassMath.formatSingleCoordinate(it, "N", "S")
        } ?: when {
            needsPermission -> "Tap GPS"
            isSearching -> "Locating…"
            else -> "--"
        }

        val lonText = state.longitude?.let {
            CompassMath.formatSingleCoordinate(it, "E", "W")
        } ?: when {
            needsPermission -> "Tap GPS"
            isSearching -> "Locating…"
            else -> "--"
        }

        SmallTelemetryGlassCard(
            icon = ImageVector.vectorResource(R.drawable.ic_terrain),
            label = stringResource(R.string.altitude_label),
            value = altText,
            isPlaceholder = state.altitudeMeters == null,
            onClick = clickAction,
            modifier = Modifier
                .weight(1f)
                .testTag("telemetry_altitude"),
        )

        SmallTelemetryGlassCard(
            icon = Icons.Rounded.LocationOn,
            label = stringResource(R.string.latitude_label),
            value = latText,
            isPlaceholder = state.latitude == null,
            onClick = clickAction,
            modifier = Modifier
                .weight(1f)
                .testTag("telemetry_latitude"),
        )

        SmallTelemetryGlassCard(
            icon = ImageVector.vectorResource(R.drawable.ic_public),
            label = stringResource(R.string.longitude_label),
            value = lonText,
            isPlaceholder = state.longitude == null,
            onClick = clickAction,
            modifier = Modifier
                .weight(1f)
                .testTag("telemetry_longitude"),
        )
    }
}

@Composable
private fun SmallTelemetryGlassCard(
    icon: ImageVector,
    label: String,
    value: String,
    isPlaceholder: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    GlassPanel(
        modifier = modifier
            .heightIn(min = 90.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        cornerRadius = 18.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonBlue,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 12.sp),
                color = MutedSilver,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isPlaceholder) NeonBlueBright.copy(alpha = 0.85f) else CrispWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GlassCardGlow.copy(alpha = 0.72f),
                        GlassCardBase.copy(alpha = 0.96f),
                    ),
                    center = Offset(120f, 30f),
                    radius = 480f,
                ),
                shape = shape,
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlassCardBorderBright.copy(alpha = 0.58f),
                        GlassCardBorder.copy(alpha = 0.24f),
                    ),
                ),
                shape = shape,
            ),
    ) {
        content()
    }
}

@Composable
private fun AlertBannerStack(
    state: CompassUiState,
    onOpenCalibration: () -> Unit,
    onDismissCalibration: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRefreshLocation: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnimatedVisibility(
            visible = !state.hasCompassHardware,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val needsPermission = state.gpsStatus == GpsStatus.PERMISSION_REQUIRED
            val isLocked = state.hasGpsBearingFix
            val accentColor = when {
                needsPermission -> AmberAlert
                isLocked -> SignalEmerald
                else -> NeonBlueBright
            }
            val containerColor = when {
                needsPermission -> AmberAlertContainer
                isLocked -> GlassCardGlow.copy(alpha = 0.7f)
                else -> GlassCardGlow.copy(alpha = 0.85f)
            }
            val title = when {
                needsPermission -> stringResource(R.string.gps_compass_permission_title)
                isLocked -> stringResource(R.string.gps_compass_active_title)
                else -> stringResource(R.string.gps_compass_walk_title)
            }
            val detail = when {
                needsPermission -> stringResource(R.string.gps_compass_permission_detail)
                isLocked -> stringResource(R.string.gps_compass_active_detail)
                else -> stringResource(R.string.gps_compass_walk_detail)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)),
                onClick = {
                    if (needsPermission) {
                        onRequestLocationPermission()
                    } else {
                        onRefreshLocation()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gps_compass_mode_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor,
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.hasCompassHardware && state.isMagneticInterference,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TacticalRedContainer,
                border = BorderStroke(1.dp, TacticalRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("magnetic_interference_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_warning_amber),
                        contentDescription = null,
                        tint = TacticalRed,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.magnetic_interference_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalRed,
                        )
                        Text(
                            text = stringResource(
                                R.string.magnetic_interference_detail,
                                state.magneticFieldMicroTesla,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.hasCompassHardware && state.needsCalibration && !state.isCalibrationDismissed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AmberAlertContainer,
                border = BorderStroke(1.dp, AmberAlert),
                onClick = onOpenCalibration,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calibration_prompt_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_tune),
                        contentDescription = null,
                        tint = AmberAlert,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.calibration_prompt_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberAlert,
                        )
                        Text(
                            text = stringResource(
                                R.string.calibration_prompt_detail,
                                state.sensorAccuracy.label,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite.copy(alpha = 0.9f),
                        )
                    }
                    TextButton(
                        onClick = onDismissCalibration,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberAlert,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveAdMobBanner(
    adUnitId: String,
    adsInitialized: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var containerWidthDp by remember { mutableStateOf(0) }

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                val dpWidth = with(density) { size.width.toDp().value.roundToInt() }
                if (dpWidth > 0 && dpWidth != containerWidthDp) {
                    containerWidthDp = dpWidth
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (adsInitialized && containerWidthDp > 0) {
            key(adUnitId, containerWidthDp) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { context ->
                        AdView(context).apply {
                            this.adUnitId = adUnitId
                            val adaptiveSize = runCatching {
                                @Suppress("DEPRECATION")
                                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                                    context,
                                    containerWidthDp,
                                )
                            }.getOrElse {
                                AdSize.BANNER
                            }
                            setAdSize(adaptiveSize)
                            runCatching {
                                loadAd(AdRequest.Builder().build())
                            }
                        }
                    },
                    onRelease = { adView ->
                        runCatching { adView.destroy() }
                    },
                )
            }
        }
    }
}

@Composable
private fun GlassBottomNavBar(
    selectedTab: CompassTab,
    onSelectTab: (CompassTab) -> Unit,
) {
    val shape = RoundedCornerShape(30.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(GlassCardGlow.copy(alpha = 0.55f), GlassCardBase),
                ),
                shape = shape,
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlassCardBorderBright.copy(alpha = 0.45f),
                        GlassCardBorder.copy(alpha = 0.25f),
                    ),
                ),
                shape = shape,
            )
            .padding(4.dp)
            .testTag("bottom_nav_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BottomNavPillItem(
            icon = ImageVector.vectorResource(R.drawable.ic_explore),
            label = stringResource(R.string.tab_compass),
            selected = selectedTab == CompassTab.COMPASS,
            onClick = { onSelectTab(CompassTab.COMPASS) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_compass"),
        )
        BottomNavPillItem(
            icon = Icons.Rounded.Info,
            label = stringResource(R.string.tab_about),
            selected = selectedTab == CompassTab.ABOUT,
            onClick = { onSelectTab(CompassTab.ABOUT) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_about"),
        )
    }
}

@Composable
private fun BottomNavPillItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    val contentColor = if (selected) NeonBlueBright else MutedSilver

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    NeonBlue.copy(alpha = 0.38f),
                                    GlassCardGlow.copy(alpha = 0.85f),
                                ),
                            ),
                            shape = shape,
                        )
                        .border(
                            width = 1.dp,
                            color = NeonBlue.copy(alpha = 0.58f),
                            shape = shape,
                        )
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 12.sp,
                ),
                color = contentColor,
            )
        }
    }
}

@Composable
private fun AboutDiagnosticsContent(
    state: CompassUiState,
    nativeAd: NativeAd?,
    onOpenCalibration: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.about_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite,
                )
                Text(
                    text = stringResource(R.string.about_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSilver,
                )
            }
        }

        GlassPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val fieldDisplay = if (!state.hasCompassHardware) {
                    stringResource(R.string.magnetic_field_not_present)
                } else {
                    val fieldVal = if (state.magneticFieldMicroTesla > 0f) {
                        String.format(Locale.US, "%.1f µT", state.magneticFieldMicroTesla)
                    } else {
                        "-- µT"
                    }
                    "$fieldVal (${if (state.isMagneticInterference) "INTERFERENCE" else "NOMINAL"})"
                }
                DiagnosticRow(
                    label = "Magnetic Field",
                    value = fieldDisplay,
                    valueColor = when {
                        !state.hasCompassHardware -> NeonBlueBright
                        state.isMagneticInterference -> TacticalRed
                        else -> SignalEmerald
                    },
                )
                HorizontalDivider(color = GlassCardBorder.copy(alpha = 0.4f))
                DiagnosticRow(
                    label = "Heading Source",
                    value = state.headingSource.label,
                    valueColor = NeonBlueBright,
                )
                HorizontalDivider(color = GlassCardBorder.copy(alpha = 0.4f))
                DiagnosticRow(
                    label = "Heading Accuracy",
                    value = if (state.hasCompassHardware) {
                        "${state.sensorAccuracy.label} (±${state.estimatedErrorDegrees}°)"
                    } else if (state.hasGpsBearingFix) {
                        "GPS LOCK (±${state.estimatedErrorDegrees}°)"
                    } else {
                        "WALK TO LOCK"
                    },
                    valueColor = if (state.hasCompassHardware && state.needsCalibration) AmberAlert else CrispWhite,
                )
                HorizontalDivider(color = GlassCardBorder.copy(alpha = 0.4f))
                DiagnosticRow(
                    label = "Device Tilt",
                    value = String.format(
                        Locale.US,
                        "Pitch %.1f° · Roll %.1f°",
                        state.pitchDegrees,
                        state.rollDegrees,
                    ),
                    valueColor = if (state.isLevel) NeonBlueBright else MutedSilver,
                )
            }
        }

        if (state.hasCompassHardware) {
            Button(
                onClick = onOpenCalibration,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonBlue,
                    contentColor = CrispWhite,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = stringResource(R.string.calibrate_now),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        if (nativeAd != null) {
            AdMobNativeAdCard(
                nativeAd = nativeAd,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admob_native_ad"),
            )
        }
    }
}

@Composable
private fun AdMobNativeAdCard(
    nativeAd: NativeAd,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val inflater = LayoutInflater.from(ctx)
            val adView = inflater.inflate(R.layout.native_ad_card, null) as NativeAdView
            populateNativeAdView(nativeAd, adView)
            adView
        },
        update = { adView ->
            populateNativeAdView(nativeAd, adView)
        },
    )
}

private fun populateNativeAdView(
    nativeAd: NativeAd,
    adView: NativeAdView,
) {
    adView.headlineView = adView.findViewById(R.id.ad_headline)
    adView.bodyView = adView.findViewById(R.id.ad_body)
    adView.callToActionView = adView.findViewById(R.id.ad_call_to_action)
    adView.iconView = adView.findViewById(R.id.ad_app_icon)
    adView.advertiserView = adView.findViewById(R.id.ad_advertiser)
    adView.mediaView = adView.findViewById(R.id.ad_media)

    (adView.headlineView as? TextView)?.text = nativeAd.headline

    val bodyView = adView.bodyView as? TextView
    if (nativeAd.body == null) {
        bodyView?.visibility = View.GONE
    } else {
        bodyView?.visibility = View.VISIBLE
        bodyView?.text = nativeAd.body
    }

    val ctaView = adView.callToActionView as? AndroidButton
    if (nativeAd.callToAction == null) {
        ctaView?.visibility = View.GONE
    } else {
        ctaView?.visibility = View.VISIBLE
        ctaView?.text = nativeAd.callToAction
    }

    val iconView = adView.iconView as? ImageView
    val iconDrawable = nativeAd.icon?.drawable
    if (iconDrawable == null) {
        iconView?.visibility = View.GONE
    } else {
        iconView?.setImageDrawable(iconDrawable)
        iconView?.visibility = View.VISIBLE
    }

    val advertiserView = adView.advertiserView as? TextView
    if (nativeAd.advertiser == null) {
        advertiserView?.visibility = View.GONE
    } else {
        advertiserView?.text = nativeAd.advertiser
        advertiserView?.visibility = View.VISIBLE
    }

    val mediaView = adView.mediaView
    val mediaContent = nativeAd.mediaContent
    if (mediaContent == null) {
        mediaView?.visibility = View.GONE
    } else {
        mediaView?.visibility = View.VISIBLE
        mediaView?.mediaContent = mediaContent
    }

    adView.setNativeAd(nativeAd)
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MutedSilver,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

@Composable
private fun SettingsBottomSheetContent(
    hapticsEnabled: Boolean,
    hasCompassHardware: Boolean,
    onToggleHaptics: () -> Unit,
    onOpenCalibration: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            color = CrispWhite,
        )

        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.haptic_feedback_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite,
                    )
                    Text(
                        text = stringResource(R.string.haptic_feedback_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                    )
                }
                Switch(
                    checked = hapticsEnabled,
                    onCheckedChange = { onToggleHaptics() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CrispWhite,
                        checkedTrackColor = NeonBlue,
                    ),
                )
            }
        }

        if (hasCompassHardware) {
            Button(
                onClick = onOpenCalibration,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonBlueGlow,
                    contentColor = NeonBlueBright,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = stringResource(R.string.calibrate_now),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonBlue,
                contentColor = CrispWhite,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(
                text = stringResource(R.string.done),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun CalibrationBottomSheetContent(
    accuracy: SensorAccuracy,
    onDismiss: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "figure8")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "figure8_phase",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.calibration_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            color = CrispWhite,
            textAlign = TextAlign.Center,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(TrueBlack, RoundedCornerShape(16.dp))
                .border(1.dp, GlassCardBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rx = size.width * 0.36f
                val ry = size.height * 0.34f

                val path = Path()
                val steps = 120
                for (i in 0..steps) {
                    val t = (i.toFloat() / steps) * 2f * PI.toFloat()
                    val x = cx + rx * sin(t)
                    val y = cy + ry * sin(2f * t) * 0.7f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = SubtleSlate.copy(alpha = 0.55f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )

                val dotX = cx + rx * sin(phase)
                val dotY = cy + ry * sin(2f * phase) * 0.7f
                drawCircle(
                    color = NeonBlue.copy(alpha = 0.28f),
                    radius = 16.dp.toPx(),
                    center = Offset(dotX, dotY),
                )
                drawCircle(
                    color = NeonBlueBright,
                    radius = 7.dp.toPx(),
                    center = Offset(dotX, dotY),
                )
            }
        }

        Text(
            text = "Current Accuracy: ${accuracy.label} (±${accuracy.estimatedErrorDegrees}°)",
            style = MaterialTheme.typography.labelLarge,
            color = when (accuracy) {
                SensorAccuracy.HIGH -> SignalEmerald
                SensorAccuracy.MEDIUM -> NeonBlueBright
                SensorAccuracy.LOW, SensorAccuracy.UNRELIABLE -> AmberAlert
            },
        )

        Text(
            text = stringResource(R.string.calibration_sheet_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MutedSilver,
            textAlign = TextAlign.Center,
        )

        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonBlue,
                contentColor = CrispWhite,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(
                text = stringResource(R.string.done),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
