package com.alpha.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.firebase.functions.FirebaseFunctions
import io.livekit.android.LiveKit
import io.livekit.android.room.Room
import kotlinx.coroutines.launch

/**
 * LiveKit-backed voice connection. The server token is minted by the
 * authenticated Firebase callable function; API secrets never ship in the APK.
 */
@Composable
fun LiveVoiceControls(roomId: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val functions = remember { FirebaseFunctions.getInstance("europe-west1") }
    var liveRoom by remember { mutableStateOf<Room?>(null) }
    var connected by remember { mutableStateOf(false) }
    var microphoneOn by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Ses odasına bağlanmaya hazır.") }

    fun connectToVoice() {
        busy = true
        message = "Güvenli ses bağlantısı hazırlanıyor..."
        functions.getHttpsCallable("createVoiceToken")
            .call(mapOf("roomId" to roomId))
            .addOnSuccessListener { result ->
                val payload = result.data as? Map<*, *>
                val serverUrl = payload?.get("url") as? String
                val token = payload?.get("token") as? String
                if (serverUrl.isNullOrBlank() || token.isNullOrBlank()) {
                    busy = false
                    message = "Ses sunucusu yanıtı geçersiz."
                    return@addOnSuccessListener
                }
                scope.launch {
                    try {
                        val lkRoom = LiveKit.create(context.applicationContext)
                        liveRoom = lkRoom
                        lkRoom.connect(serverUrl, token)
                        lkRoom.localParticipant.setMicrophoneEnabled(true)
                        connected = true
                        microphoneOn = true
                        message = "Ses odasına bağlandın."
                    } catch (error: Throwable) {
                        liveRoom?.release()
                        liveRoom = null
                        connected = false
                        microphoneOn = false
                        message = error.localizedMessage ?: "Ses bağlantısı kurulamadı."
                    } finally {
                        busy = false
                    }
                }
            }
            .addOnFailureListener { error ->
                busy = false
                message = error.localizedMessage ?: "Ses erişim anahtarı alınamadı."
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) connectToVoice()
        else message = "Sesli konuşmak için mikrofon izni gerekli."
    }

    DisposableEffect(Unit) {
        onDispose {
            liveRoom?.disconnect()
            liveRoom?.release()
            liveRoom = null
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(message)
        if (!connected) {
            Button(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        connectToVoice()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Bağlanıyor..." else "Sesli odaya katıl") }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(androidx.compose.ui.unit.dp(8)), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val activeRoom = liveRoom ?: return@Button
                        scope.launch {
                            try {
                                val next = !microphoneOn
                                activeRoom.localParticipant.setMicrophoneEnabled(next)
                                microphoneOn = next
                                message = if (next) "Mikrofonun açık." else "Mikrofonun kapalı."
                            } catch (error: Throwable) {
                                message = error.localizedMessage ?: "Mikrofon değiştirilemedi."
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(if (microphoneOn) "Mikrofonu kapat" else "Mikrofonu aç") }
                OutlinedButton(
                    onClick = {
                        liveRoom?.disconnect()
                        liveRoom?.release()
                        liveRoom = null
                        connected = false
                        microphoneOn = false
                        message = "Ses bağlantısından ayrıldın."
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Sesten ayrıl") }
            }
        }
    }
}
