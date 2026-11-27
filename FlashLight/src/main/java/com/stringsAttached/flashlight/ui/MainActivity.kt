package com.stringsAttached.flashlight.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.stringsAttached.flashlight.controller.FlashlightController
import com.stringsAttached.flashlight.controller.FlashlightState
import com.stringsAttached.flashlight.controller.TorchMode
import com.stringsAttached.flashlight.services.TorchService
import com.stringsAttached.flashlight.ui.theme.AmberGlow
import com.stringsAttached.flashlight.ui.theme.CyanGlow
import com.stringsAttached.flashlight.ui.theme.DarkBackground
import com.stringsAttached.flashlight.ui.theme.DarkSurface
import com.stringsAttached.flashlight.ui.theme.DarkSurfaceVariant
import com.stringsAttached.flashlight.ui.theme.FlashlightTheme
import com.stringsAttached.flashlight.ui.theme.RedGlow
import com.stringsAttached.flashlight.ui.theme.ScreenAmber
import com.stringsAttached.flashlight.ui.theme.ScreenCrimson
import com.stringsAttached.flashlight.ui.theme.ScreenCyan
import com.stringsAttached.flashlight.ui.theme.ScreenEmerald
import com.stringsAttached.flashlight.ui.theme.ScreenLavender
import com.stringsAttached.flashlight.ui.theme.ScreenWarmYellow
import com.stringsAttached.flashlight.ui.theme.ScreenWhite
import com.stringsAttached.flashlight.ui.theme.TextMuted
import com.stringsAttached.flashlight.ui.theme.TextPrimary
import com.stringsAttached.flashlight.ui.theme.TextSecondary
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] == true
        FlashlightController.setHasCameraPermission(cameraGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        MobileAds.initialize(this) {}
        FlashlightController.initialize(applicationContext)

        checkAndRequestPermissions()

        // Start Foreground Service so flashlight service is alive
        val serviceIntent = Intent(this, TorchService::class.java)
        try {
            ContextCompat.startForegroundService(this, serviceIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        setContent {
            FlashlightTheme {
                FlashlightMainScreen()
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.CAMERA)
        } else {
            FlashlightController.setHasCameraPermission(true)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }
}

@Composable
fun FlashlightMainScreen() {
    val context = LocalContext.current
    val state by FlashlightController.state.collectAsState()

    var batteryLevel by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var isScreenExpanded by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }

    // Register battery monitor
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                intent?.let {
                    val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    if (level >= 0 && scale > 0) {
                        batteryLevel = (level * 100) / scale
                    }
                    val status = it.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                            status == BatteryManager.BATTERY_STATUS_FULL
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        context.registerReceiver(receiver, filter)
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    // Keep screen on when screen light mode is expanded
    val activity = context as? ComponentActivity
    LaunchedEffect(state.isScreenLightActive, isScreenExpanded) {
        val window = activity?.window ?: return@LaunchedEffect
        if (state.isScreenLightActive && isScreenExpanded) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val params = window.attributes
            params.screenBrightness = state.screenBrightness
            window.attributes = params
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val params = window.attributes
            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = params
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
        Scaffold(
            containerColor = DarkBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBarSection(
                    batteryLevel = batteryLevel,
                    isCharging = isCharging,
                    isHapticEnabled = state.isHapticEnabled,
                    onToggleHaptic = { FlashlightController.toggleHaptic() },
                    onShowInfo = { showInfoSheet = true },
                    modifier = Modifier.statusBarsPadding()
                )
            },
            bottomBar = {
                BannerAdView(modifier = Modifier.navigationBarsPadding())
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Power Section
                MainPowerButton(
                    state = state,
                    onToggle = { FlashlightController.toggleTorch(context) }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Mode Selector Tabs
                ModeSelectorSection(
                    currentMode = state.mode,
                    onModeSelected = { FlashlightController.setMode(context, it) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Active Mode Controls Card
                ModeControlCard(
                    state = state,
                    onExpandScreen = { isScreenExpanded = true }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Auto-Off Timer Card
                AutoOffTimerCard(
                    timerMinutes = state.timerMinutes,
                    remainingSeconds = state.timerRemainingSeconds,
                    onTimerSelected = { FlashlightController.setAutoOffTimer(context, it) }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Full Screen Soft Light Overlay
        AnimatedVisibility(
            visible = state.isScreenLightActive && isScreenExpanded,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            FullScreenLightOverlay(
                colorHex = state.screenColorHex,
                brightness = state.screenBrightness,
                onDismiss = { isScreenExpanded = false }
            )
        }

        // Controls & Icon Guide Info Bottom Sheet
        if (showInfoSheet) {
            AppInfoBottomSheet(onDismiss = { showInfoSheet = false })
        }
    }
}

@Composable
fun TopAppBarSection(
    batteryLevel: Int,
    isCharging: Boolean,
    isHapticEnabled: Boolean,
    onToggleHaptic: () -> Unit,
    onShowInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "FLASH LIGHT",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                ),
                color = TextPrimary
            )
            Text(
                text = "PREMIUM EDITION",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                ),
                color = CyanGlow
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Progressive Battery Status Chip
            ProgressiveBatteryChip(
                batteryLevel = batteryLevel,
                isCharging = isCharging
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Haptic Toggle Button
            IconButton(
                onClick = onToggleHaptic,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isHapticEnabled) DarkSurface else DarkBackground)
                    .border(1.dp, if (isHapticEnabled) CyanGlow.copy(alpha = 0.5f) else DarkSurfaceVariant, CircleShape)
                    .size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Vibration,
                    contentDescription = "Haptic Feedback",
                    tint = if (isHapticEnabled) CyanGlow else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Info Guide Button
            IconButton(
                onClick = onShowInfo,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(DarkSurface)
                    .border(1.dp, CyanGlow.copy(alpha = 0.5f), CircleShape)
                    .size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "App Guide",
                    tint = CyanGlow,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun MainPowerButton(
    state: FlashlightState,
    onToggle: () -> Unit
) {
    val activeColor = when (state.mode) {
        TorchMode.TORCH -> CyanGlow
        TorchMode.STROBE -> AmberGlow
        TorchMode.SOS -> RedGlow
        TorchMode.SCREEN -> Color(state.screenColorHex)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "powerPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (state.isTorchOn) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = if (state.isTorchOn) 0.05f else 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(230.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle
                )
        ) {
            // Outer Glowing Ring Pulse
            if (state.isTorchOn) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(activeColor.copy(alpha = pulseAlpha))
                )
            }

            // Middle Glass Rim
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (state.isTorchOn) activeColor.copy(alpha = 0.25f) else DarkSurface,
                                DarkBackground
                            )
                        )
                    )
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(
                            colors = if (state.isTorchOn) {
                                listOf(activeColor, activeColor.copy(alpha = 0.4f))
                            } else {
                                listOf(DarkSurfaceVariant, DarkSurface)
                            }
                        ),
                        shape = CircleShape
                    )
            )

            // Center Button Core
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(140.dp)
                    .clip(CircleShape)
                    .background(
                        if (state.isTorchOn) {
                            Brush.linearGradient(
                                colors = listOf(activeColor, activeColor.copy(alpha = 0.8f))
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(DarkSurfaceVariant, DarkSurface)
                            )
                        }
                    )
            ) {
                Icon(
                    imageVector = if (state.isTorchOn) Icons.Default.PowerSettingsNew else Icons.Default.FlashlightOff,
                    contentDescription = "Toggle Torch",
                    tint = if (state.isTorchOn) DarkBackground else TextMuted,
                    modifier = Modifier.size(56.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Status Subtitle Label
        val statusText = when {
            !state.isTorchOn -> "TAP TO TURN ON"
            state.mode == TorchMode.TORCH -> "TORCH ACTIVE"
            state.mode == TorchMode.STROBE -> "STROBE ACTIVE (${state.strobeFrequencyHz} HZ)"
            state.mode == TorchMode.SOS -> "SOS SIGNAL TRANSMITTING"
            state.mode == TorchMode.SCREEN -> "SCREEN SOFT LIGHT ACTIVE"
            else -> "ACTIVE"
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            ),
            color = if (state.isTorchOn) activeColor else TextSecondary
        )
    }
}

@Composable
fun ModeSelectorSection(
    currentMode: TorchMode,
    onModeSelected: (TorchMode) -> Unit
) {
    val modes = TorchMode.entries.toTypedArray()
    val selectedIndex = modes.indexOf(currentMode)

    TabRow(
        selectedTabIndex = selectedIndex,
        containerColor = DarkSurface,
        contentColor = CyanGlow,
        indicator = { tabPositions ->
            if (selectedIndex in tabPositions.indices) {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                    height = 3.dp,
                    color = CyanGlow
                )
            }
        },
        divider = {},
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, DarkSurfaceVariant, RoundedCornerShape(14.dp))
    ) {
        modes.forEach { mode ->
            val isSelected = mode == currentMode
            val icon = when (mode) {
                TorchMode.TORCH -> Icons.Default.FlashlightOn
                TorchMode.STROBE -> Icons.Default.GraphicEq
                TorchMode.SOS -> Icons.Default.Sos
                TorchMode.SCREEN -> Icons.Default.WbSunny
            }

            Tab(
                selected = isSelected,
                onClick = { onModeSelected(mode) },
                text = {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) CyanGlow else TextSecondary
                    )
                },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.title,
                        tint = if (isSelected) CyanGlow else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun ModeControlCard(
    state: FlashlightState,
    onExpandScreen: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DarkSurfaceVariant, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            when (state.mode) {
                TorchMode.TORCH -> {
                    Text(
                        text = "STANDARD TORCH",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.isHardwareStrengthSupported) {
                            "Hardware Brightness Control Available"
                        } else {
                            "Standard Ultra-Bright LED Flashlight"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (state.isHardwareStrengthSupported) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Brightness Level",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "${state.brightnessLevel} / ${state.maxBrightnessLevel}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyanGlow
                            )
                        }
                        Slider(
                            value = state.brightnessLevel.toFloat(),
                            onValueChange = { level ->
                                FlashlightController.setHardwareBrightness(context, level.toInt())
                            },
                            valueRange = 1f..state.maxBrightnessLevel.toFloat(),
                            steps = (state.maxBrightnessLevel - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = CyanGlow,
                                activeTrackColor = CyanGlow,
                                inactiveTrackColor = DarkSurfaceVariant
                            )
                        )
                    }
                }

                TorchMode.STROBE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "STROBE FREQUENCY",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "${state.strobeFrequencyHz} Hz",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AmberGlow
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Slider(
                        value = state.strobeFrequencyHz.toFloat(),
                        onValueChange = { hz ->
                            FlashlightController.setStrobeFrequency(context, hz.toInt())
                        },
                        valueRange = 1f..20f,
                        steps = 18,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberGlow,
                            activeTrackColor = AmberGlow,
                            inactiveTrackColor = DarkSurfaceVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Preset Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(2 to "2 Hz", 8 to "8 Hz", 14 to "14 Hz", 20 to "20 Hz").forEach { (hz, label) ->
                            val isSelected = state.strobeFrequencyHz == hz
                            FilterChip(
                                selected = isSelected,
                                onClick = { FlashlightController.setStrobeFrequency(context, hz) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberGlow,
                                    selectedLabelColor = DarkBackground,
                                    containerColor = DarkBackground,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = DarkSurfaceVariant,
                                    selectedBorderColor = AmberGlow
                                )
                            )
                        }
                    }
                }

                TorchMode.SOS -> {
                    Text(
                        text = "EMERGENCY SOS BEACON",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = RedGlow
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Flashes international Morse code SOS (... --- ...) signal repeatedly for emergencies and signalling.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(RedGlow.copy(alpha = 0.15f))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SIGNAL: • • • — — — • • •",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp
                            ),
                            color = RedGlow
                        )
                    }
                }

                TorchMode.SCREEN -> {
                    Text(
                        text = "SCREEN LIGHT / SOFT LIGHT",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Uses phone screen as a gentle soft light. Perfect for reading without harsh flash.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Color Swatches
                    Text(
                        text = "Select Color Theme",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val colorOptions = listOf(
                        ScreenWhite to "White",
                        ScreenWarmYellow to "Warm",
                        ScreenAmber to "Amber",
                        ScreenCrimson to "Red",
                        ScreenCyan to "Cyan",
                        ScreenLavender to "Purple",
                        ScreenEmerald to "Green"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        colorOptions.forEach { (color, _) ->
                            val isSelected = state.screenColorHex == color.toArgb().toLong()
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) CyanGlow else DarkSurfaceVariant,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        FlashlightController.setScreenColor(color.toArgb().toLong())
                                    }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Screen Brightness Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Screen Brightness",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${(state.screenBrightness * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = CyanGlow
                        )
                    }

                    Slider(
                        value = state.screenBrightness,
                        onValueChange = { b -> FlashlightController.setScreenBrightness(b) },
                        valueRange = 0.1f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyanGlow,
                            activeTrackColor = CyanGlow,
                            inactiveTrackColor = DarkSurfaceVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyanGlow.copy(alpha = 0.15f))
                            .clickable { onExpandScreen() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = "Expand",
                                tint = CyanGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "EXPAND FULL SCREEN SOFT LIGHT",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyanGlow
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AutoOffTimerCard(
    timerMinutes: Int,
    remainingSeconds: Int,
    onTimerSelected: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DarkSurfaceVariant, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Timer",
                        tint = CyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AUTO-OFF TIMER",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                if (remainingSeconds > 0) {
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyanGlow
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0 to "Off", 1 to "1m", 5 to "5m", 10 to "10m", 15 to "15m").forEach { (min, label) ->
                    val isSelected = timerMinutes == min
                    FilterChip(
                        selected = isSelected,
                        onClick = { onTimerSelected(min) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanGlow,
                            selectedLabelColor = DarkBackground,
                            containerColor = DarkBackground,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = DarkSurfaceVariant,
                            selectedBorderColor = CyanGlow
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun FullScreenLightOverlay(
    colorHex: Long,
    brightness: Float,
    onDismiss: () -> Unit
) {
    val displayColor = Color(colorHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(displayColor)
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 48.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Tap Anywhere to Exit Soft Light Screen",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppInfoBottomSheet(
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(DarkSurfaceVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Info Guide",
                    tint = CyanGlow,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "APP CONTROLS GUIDE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            InfoItemRow(
                icon = Icons.Default.Vibration,
                iconTint = CyanGlow,
                title = "Haptic Vibration Toggle",
                description = "Toggles tactile click vibration feedback when pressing buttons, changing modes, or adjusting sliders."
            )

            InfoItemRow(
                icon = Icons.Default.FlashlightOn,
                iconTint = CyanGlow,
                title = "Standard Torch Mode",
                description = "Ultra-bright camera LED flashlight. Supports hardware brightness level sliders on Android 13+ devices."
            )

            InfoItemRow(
                icon = Icons.Default.GraphicEq,
                iconTint = AmberGlow,
                title = "Strobe Light Mode",
                description = "Adjustable frequency strobe light (1 Hz to 20 Hz) with quick preset chips for signalling or visual effects."
            )

            InfoItemRow(
                icon = Icons.Default.Sos,
                iconTint = RedGlow,
                title = "SOS Emergency Beacon",
                description = "Flashes international Morse code SOS emergency signal (... --- ...) repeatedly for signalling emergencies."
            )

            InfoItemRow(
                icon = Icons.Default.WbSunny,
                iconTint = ScreenWarmYellow,
                title = "Screen Soft Light",
                description = "Uses your phone screen as a gentle soft light panel with custom colors and brightness adjustment."
            )

            InfoItemRow(
                icon = Icons.Default.Timer,
                iconTint = CyanGlow,
                title = "Auto-Off Timer",
                description = "Automatically turns off the flashlight after 1 min, 5 min, 10 min, or 15 min."
            )

            InfoItemRow(
                icon = Icons.Default.PowerSettingsNew,
                iconTint = CyanGlow,
                title = "Quick Settings Tile",
                description = "Toggle the flashlight directly from your phone's top status bar quick settings pull-down menu without opening the app."
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun InfoItemRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(DarkBackground)
                .border(1.dp, DarkSurfaceVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun ProgressiveBatteryChip(
    batteryLevel: Int,
    isCharging: Boolean
) {
    val levelFraction = (batteryLevel.coerceIn(0, 100) / 100f)

    val fillColor = when {
        isCharging -> CyanGlow
        batteryLevel < 20 -> RedGlow
        batteryLevel < 50 -> AmberGlow
        else -> CyanGlow
    }

    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Progressive Capsule Battery Fill Bar
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(13.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DarkBackground)
                    .border(1.dp, fillColor.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(1.5.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(levelFraction)
                        .clip(RoundedCornerShape(2.dp))
                        .background(fillColor)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            if (isCharging) {
                Icon(
                    imageVector = Icons.Default.BatteryChargingFull,
                    contentDescription = "Charging",
                    tint = CyanGlow,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
            }

            Text(
                text = "$batteryLevel%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
        }
    }
}

@Composable
fun BannerAdView(modifier: Modifier = Modifier) {
    val adUnitId = if (com.stringsAttached.flashlight.BuildConfig.DEBUG) {
        "ca-app-pub-3940256099942544/6300978111" // Google Official AdMob Test Unit ID for 100% test fill
    } else {
        "ca-app-pub-5063249550068137/8209550203" // Real Production Ad Unit ID
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(DarkSurface)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { context ->
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    setAdUnitId(adUnitId)
                    adListener = object : com.google.android.gms.ads.AdListener() {
                        override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                            android.util.Log.e("AdMob", "Banner Ad failed to load: ${error.message} (code ${error.code})")
                        }

                        override fun onAdLoaded() {
                            android.util.Log.d("AdMob", "Banner Ad loaded successfully!")
                        }
                    }
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}
