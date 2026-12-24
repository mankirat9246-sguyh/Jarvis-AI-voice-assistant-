package com.example.voice

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.model.PunjabiScriptMode
import java.net.URLEncoder

private const val TAG = "DeviceActionExecutor"

data class ActionResult(
    val success: Boolean,
    val feedbackGurmukhi: String,
    val feedbackRoman: String,
    val label: String,
    val switchedCharacter: Int? = null,
) {
    fun localizedFeedback(mode: PunjabiScriptMode): String =
        if (mode == PunjabiScriptMode.GURMUKHI) feedbackGurmukhi else feedbackRoman
}

class DeviceActionExecutor(private val context: Context) {
    private var torchEnabled = false

    fun execute(action: ParsedAction): ActionResult {
        return when (action) {
            is ParsedAction.OpenCamera -> launchIntent(
                intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                okGu = "ਕੈਮਰਾ ਖੋਲ੍ਹ ਦਿੱਤਾ Boss!",
                okRo = "Camera khol ditta Boss!",
                failGu = "ਕੈਮਰਾ ਇਸ ਡਿਵਾਈਸ ਤੇ ਨਹੀਂ ਮਿਲਿਆ Boss।",
                failRo = "Camera is device te nahi milya Boss.",
                label = "CAMERA",
            )

            is ParsedAction.OpenSettings -> launchIntent(
                intent = Intent(Settings.ACTION_SETTINGS),
                okGu = "ਸੈਟਿੰਗਜ਼ ਖੋਲ੍ਹ ਦਿੱਤੀਆਂ Boss!",
                okRo = "Settings khol dittian Boss!",
                failGu = "ਸੈਟਿੰਗਜ਼ ਨਹੀਂ ਖੁੱਲ੍ਹੀਆਂ Boss।",
                failRo = "Settings nahi khullian Boss.",
                label = "SETTINGS",
            )

            is ParsedAction.OpenCalculator -> launchIntent(
                intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_CALCULATOR)
                },
                okGu = "ਕੈਲਕੂਲੇਟਰ ਖੋਲ੍ਹ ਦਿੱਤਾ Boss!",
                okRo = "Calculator khol ditta Boss!",
                failGu = "ਕੈਲਕੂਲੇਟਰ ਐਪ ਨਹੀਂ ਮਿਲੀ Boss।",
                failRo = "Calculator app nahi mili Boss.",
                label = "CALC",
            )

            is ParsedAction.OpenCalendar -> launchIntent(
                intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_CALENDAR)
                },
                okGu = "ਕੈਲੰਡਰ ਖੋਲ੍ਹ ਦਿੱਤਾ Boss!",
                okRo = "Calendar khol ditta Boss!",
                failGu = "ਕੈਲੰਡਰ ਐਪ ਨਹੀਂ ਮਿਲੀ Boss।",
                failRo = "Calendar app nahi mili Boss.",
                label = "CALENDAR",
            )

            is ParsedAction.SetTorch -> toggleTorch(action.enabled)

            is ParsedAction.OpenYouTube -> {
                val url = if (action.query.isBlank()) {
                    "https://www.youtube.com"
                } else {
                    "https://www.youtube.com/results?search_query=${encode(action.query)}"
                }
                launchIntent(
                    intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)),
                    okGu = if (action.query.isBlank()) "ਯੂਟਿਊਬ ਖੋਲ੍ਹ ਦਿੱਤਾ Boss!" else "ਯੂਟਿਊਬ ਤੇ ${action.query} ਲੱਭ ਰਿਹਾ ਹਾਂ Boss!",
                    okRo = if (action.query.isBlank()) "YouTube khol ditta Boss!" else "YouTube te ${action.query} labh reha haan Boss!",
                    failGu = "ਯੂਟਿਊਬ ਨਹੀਂ ਖੁੱਲ੍ਹ ਸਕਿਆ Boss।",
                    failRo = "YouTube nahi khull sakya Boss.",
                    label = "YOUTUBE",
                )
            }

            is ParsedAction.WebSearch -> {
                val url = "https://www.google.com/search?q=${encode(action.query)}"
                launchIntent(
                    intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)),
                    okGu = "ਗੂਗਲ ਤੇ ਖੋਜ ਖੋਲ੍ਹ ਦਿੱਤੀ Boss!",
                    okRo = "Google te search khol ditti Boss!",
                    failGu = "ਬ੍ਰਾਊਜ਼ਰ ਨਹੀਂ ਖੁੱਲ੍ਹ ਸਕਿਆ Boss।",
                    failRo = "Browser nahi khull sakya Boss.",
                    label = "SEARCH",
                )
            }

            is ParsedAction.OpenMaps -> {
                val uri = if (action.query.isBlank()) {
                    Uri.parse("geo:0,0?q=")
                } else {
                    Uri.parse("geo:0,0?q=${encode(action.query)}")
                }
                val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                val fallbackIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://maps.google.com/?q=${encode(action.query)}"),
                )
                val resolved = if (mapIntent.resolveActivity(context.packageManager) != null) {
                    mapIntent
                } else {
                    fallbackIntent
                }
                launchIntent(
                    intent = resolved,
                    okGu = "ਨਕਸ਼ਾ ਖੋਲ੍ਹ ਦਿੱਤਾ Boss!",
                    okRo = "Maps khol ditte Boss!",
                    failGu = "ਮੈਪਸ ਨਹੀਂ ਖੁੱਲ੍ਹ ਸਕੇ Boss।",
                    failRo = "Maps nahi khull sake Boss.",
                    label = "MAPS",
                )
            }

            is ParsedAction.Dial -> launchIntent(
                intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${action.phoneNumber}")),
                okGu = "ਡਾਇਲਰ ਖੋਲ੍ਹ ਦਿੱਤਾ Boss!",
                okRo = "Dialer khol ditta Boss!",
                failGu = "ਡਾਇਲਰ ਨਹੀਂ ਖੁੱਲ੍ਹ ਸਕਿਆ Boss।",
                failRo = "Dialer nahi khull sakya Boss.",
                label = "DIALER",
            )

            is ParsedAction.SetAlarm -> launchIntent(
                intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, action.hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, action.minute)
                    putExtra(AlarmClock.EXTRA_MESSAGE, action.label)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                },
                okGu = "${action.hour}:${action.minute.toString().padStart(2, '0')} ਦਾ ਅਲਾਰਮ ਸੈੱਟ ਕਰ ਦਿੱਤਾ Boss!",
                okRo = "${action.hour}:${action.minute.toString().padStart(2, '0')} da alarm set kar ditta Boss!",
                failGu = "ਅਲਾਰਮ ਐਪ ਨਹੀਂ ਮਿਲੀ Boss।",
                failRo = "Alarm app nahi mili Boss.",
                label = "ALARM",
            )

            is ParsedAction.SetTimer -> launchIntent(
                intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, action.seconds)
                    putExtra(AlarmClock.EXTRA_MESSAGE, action.label)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                },
                okGu = "${action.seconds} ਸੈਕਿੰਡ ਦਾ ਟਾਈਮਰ ਸ਼ੁਰੂ ਕਰ ਦਿੱਤਾ Boss!",
                okRo = "${action.seconds} second da timer shuru kar ditta Boss!",
                failGu = "ਟਾਈਮਰ ਐਪ ਨਹੀਂ ਮਿਲੀ Boss।",
                failRo = "Timer app nahi mili Boss.",
                label = "TIMER",
            )

            is ParsedAction.SwitchCharacter -> ActionResult(
                success = true,
                feedbackGurmukhi = "",
                feedbackRoman = "",
                label = "SWITCH #${action.number}",
                switchedCharacter = action.number,
            )
        }
    }

    private fun toggleTorch(enable: Boolean): ActionResult {
        return try {
            val cameraManager = context.getSystemService(CameraManager::class.java)
            val cameraId = cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                ActionResult(
                    success = false,
                    feedbackGurmukhi = "ਇਸ ਡਿਵਾਈਸ ਤੇ ਫਲੈਸ਼ਲਾਈਟ ਨਹੀਂ ਹੈ Boss।",
                    feedbackRoman = "Is device te flashlight nahi hai Boss.",
                    label = "TORCH N/A",
                )
            } else {
                cameraManager.setTorchMode(cameraId, enable)
                torchEnabled = enable
                ActionResult(
                    success = true,
                    feedbackGurmukhi = if (enable) "ਟਾਰਚ ਚਾਲੂ ਕਰ ਦਿੱਤੀ Boss!" else "ਟਾਰਚ ਬੰਦ ਕਰ ਦਿੱਤੀ Boss!",
                    feedbackRoman = if (enable) "Torch chalu kar ditti Boss!" else "Torch band kar ditti Boss!",
                    label = if (enable) "TORCH ON" else "TORCH OFF",
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
            ActionResult(
                success = false,
                feedbackGurmukhi = "ਟਾਰਚ ਕੰਟਰੋਲ ਨਹੀਂ ਹੋ ਸਕੀ Boss।",
                feedbackRoman = "Torch control nahi ho saki Boss.",
                label = "TORCH ERR",
            )
        }
    }

    fun isTorchEnabled(): Boolean = torchEnabled

    private fun launchIntent(
        intent: Intent,
        okGu: String,
        okRo: String,
        failGu: String,
        failRo: String,
        label: String,
    ): ActionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult(
                success = true,
                feedbackGurmukhi = okGu,
                feedbackRoman = okRo,
                label = label,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not launch intent for $label", e)
            ActionResult(
                success = false,
                feedbackGurmukhi = failGu,
                feedbackRoman = failRo,
                label = "$label ERR",
            )
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
