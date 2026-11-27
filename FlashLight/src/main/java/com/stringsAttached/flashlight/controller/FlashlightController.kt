package com.stringsAttached.flashlight.controller

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.stringsAttached.flashlight.services.TorchService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TorchMode(val title: String) {
    TORCH("Torch"),
    STROBE("Strobe"),
    SOS("SOS"),
    SCREEN("Screen Light")
}

data class FlashlightState(
    val isTorchOn: Boolean = false,
    val mode: TorchMode = TorchMode.TORCH,
    val strobeFrequencyHz: Int = 5,
    val brightnessLevel: Int = 1,
    val maxBrightnessLevel: Int = 1,
    val isHardwareStrengthSupported: Boolean = false,
    val screenColorHex: Long = 0xFFFFFFFF,
    val screenBrightness: Float = 1.0f,
    val timerMinutes: Int = 0,
    val timerRemainingSeconds: Int = 0,
    val isHapticEnabled: Boolean = true,
    val isScreenLightActive: Boolean = false,
    val hasCameraPermission: Boolean = false
)

object FlashlightController {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val _state = MutableStateFlow(FlashlightState())
    val state: StateFlow<FlashlightState> = _state.asStateFlow()

    private var cameraManager: CameraManager? = null
    private var cameraId: String? = null
    private var strobeJob: Job? = null
    private var sosJob: Job? = null
    private var timerJob: Job? = null
    private var isInitialized = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) {
                // If hardware torch status changed externally (or by us)
                if (_state.value.mode == TorchMode.TORCH && _state.value.isTorchOn != enabled) {
                    _state.update { it.copy(isTorchOn = enabled) }
                    // Update notification if initialized
                    appContext?.let { syncServiceNotification(it) }
                }
            }
        }
    }

    private var appContext: Context? = null

    fun initialize(context: Context) {
        if (isInitialized) return
        appContext = context.applicationContext
        cameraManager = appContext?.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

        try {
            val mgr = cameraManager
            if (mgr != null) {
                cameraId = mgr.cameraIdList.firstOrNull { id ->
                    mgr.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }

                cameraId?.let { id ->
                    val characteristics = mgr.getCameraCharacteristics(id)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val maxLevel = characteristics.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                        if (maxLevel > 1) {
                            val defaultLevel = characteristics.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: maxLevel
                            _state.update {
                                it.copy(
                                    isHardwareStrengthSupported = true,
                                    maxBrightnessLevel = maxLevel,
                                    brightnessLevel = defaultLevel
                                )
                            }
                        }
                    }
                    mgr.registerTorchCallback(torchCallback, null)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        isInitialized = true
    }

    fun setHasCameraPermission(granted: Boolean) {
        _state.update { it.copy(hasCameraPermission = granted) }
    }

    fun toggleTorch(context: Context) {
        if (_state.value.isTorchOn) {
            turnOff(context)
        } else {
            turnOn(context)
        }
    }

    fun turnOn(context: Context) {
        triggerHaptic(context)
        val currentMode = _state.value.mode

        if (currentMode == TorchMode.SCREEN) {
            _state.update { it.copy(isTorchOn = true, isScreenLightActive = true) }
            syncServiceNotification(context)
            return
        }

        _state.update { it.copy(isTorchOn = true, isScreenLightActive = false) }
        applyModeLogic(context)
        syncServiceNotification(context)
    }

    fun turnOff(context: Context) {
        triggerHaptic(context)
        cancelPatternJobs()
        setPhysicalTorch(false)
        _state.update { it.copy(isTorchOn = false, isScreenLightActive = false) }
        syncServiceNotification(context)
    }

    fun setMode(context: Context, newMode: TorchMode) {
        triggerHaptic(context)
        _state.update { it.copy(mode = newMode) }
        if (_state.value.isTorchOn) {
            cancelPatternJobs()
            if (newMode == TorchMode.SCREEN) {
                setPhysicalTorch(false)
                _state.update { it.copy(isScreenLightActive = true) }
            } else {
                _state.update { it.copy(isScreenLightActive = false) }
                applyModeLogic(context)
            }
            syncServiceNotification(context)
        }
    }

    fun setStrobeFrequency(context: Context, frequencyHz: Int) {
        val clamped = frequencyHz.coerceIn(1, 20)
        _state.update { it.copy(strobeFrequencyHz = clamped) }
        if (_state.value.isTorchOn && _state.value.mode == TorchMode.STROBE) {
            startStrobeLoop()
        }
    }

    fun setHardwareBrightness(context: Context, level: Int) {
        val clamped = level.coerceIn(1, _state.value.maxBrightnessLevel)
        _state.update { it.copy(brightnessLevel = clamped) }
        if (_state.value.isTorchOn && _state.value.mode == TorchMode.TORCH) {
            setPhysicalTorch(true, clamped)
        }
    }

    fun setScreenColor(colorHex: Long) {
        _state.update { it.copy(screenColorHex = colorHex) }
    }

    fun setScreenBrightness(brightness: Float) {
        _state.update { it.copy(screenBrightness = brightness.coerceIn(0.1f, 1.0f)) }
    }

    fun setAutoOffTimer(context: Context, minutes: Int) {
        triggerHaptic(context)
        timerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(timerMinutes = 0, timerRemainingSeconds = 0) }
            return
        }
        val totalSeconds = minutes * 60
        _state.update { it.copy(timerMinutes = minutes, timerRemainingSeconds = totalSeconds) }

        timerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { it.copy(timerRemainingSeconds = remaining) }
            }
            // Timer expired -> Turn off flashlight
            turnOff(context)
            _state.update { it.copy(timerMinutes = 0, timerRemainingSeconds = 0) }
        }
    }

    fun toggleHaptic() {
        _state.update { it.copy(isHapticEnabled = !it.isHapticEnabled) }
    }

    private fun applyModeLogic(context: Context) {
        cancelPatternJobs()
        when (_state.value.mode) {
            TorchMode.TORCH -> {
                setPhysicalTorch(true, _state.value.brightnessLevel)
            }
            TorchMode.STROBE -> {
                startStrobeLoop()
            }
            TorchMode.SOS -> {
                startSosLoop()
            }
            TorchMode.SCREEN -> {
                setPhysicalTorch(false)
            }
        }
    }

    private fun startStrobeLoop() {
        strobeJob?.cancel()
        strobeJob = scope.launch {
            var isOn = false
            while (_state.value.isTorchOn && _state.value.mode == TorchMode.STROBE) {
                val delayMs = 1000L / (_state.value.strobeFrequencyHz * 2)
                isOn = !isOn
                setPhysicalTorch(isOn)
                delay(delayMs.coerceAtLeast(20L))
            }
        }
    }

    private fun startSosLoop() {
        sosJob?.cancel()
        sosJob = scope.launch {
            // SOS Morse code: S (...) O (---) S (...)
            val dot = 180L
            val dash = 540L
            val intraCharGap = 180L
            val interLetterGap = 540L
            val wordGap = 1500L

            while (_state.value.isTorchOn && _state.value.mode == TorchMode.SOS) {
                // S (...)
                for (i in 0..2) {
                    setPhysicalTorch(true)
                    delay(dot)
                    setPhysicalTorch(false)
                    delay(intraCharGap)
                }
                delay(interLetterGap)

                // O (---)
                for (i in 0..2) {
                    setPhysicalTorch(true)
                    delay(dash)
                    setPhysicalTorch(false)
                    delay(intraCharGap)
                }
                delay(interLetterGap)

                // S (...)
                for (i in 0..2) {
                    setPhysicalTorch(true)
                    delay(dot)
                    setPhysicalTorch(false)
                    delay(intraCharGap)
                }
                delay(wordGap)
            }
        }
    }

    private fun cancelPatternJobs() {
        strobeJob?.cancel()
        strobeJob = null
        sosJob?.cancel()
        sosJob = null
    }

    private fun setPhysicalTorch(enabled: Boolean, level: Int = _state.value.brightnessLevel) {
        val id = cameraId ?: return
        val mgr = cameraManager ?: return
        try {
            if (enabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && _state.value.isHardwareStrengthSupported) {
                    mgr.turnOnTorchWithStrengthLevel(id, level.coerceIn(1, _state.value.maxBrightnessLevel))
                } else {
                    mgr.setTorchMode(id, true)
                }
            } else {
                mgr.setTorchMode(id, false)
            }
        } catch (e: CameraAccessException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun triggerHaptic(context: Context) {
        if (!_state.value.isHapticEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(30)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun syncServiceNotification(context: Context) {
        val intent = Intent(context, TorchService::class.java).apply {
            action = TorchService.ACTION_UPDATE_NOTIFICATION
        }
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
