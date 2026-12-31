package com.oaxaco.sound

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val Midnight = Color(0xFF080C14)
private val Panel = Color(0xCC151F30)
private val ElectricBlue = Color(0xFF55C8FF)
private val SoftText = Color(0xFFA9B7CA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OaxacoSoundApp() }
    }
}

@Composable
private fun OaxacoSoundApp() {
    val context = LocalContext.current
    val engine = remember { SoundEngine(context) }

    var queue by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedIndex by remember { mutableStateOf(0) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("Todavía no has elegido música") }
    var isPlaying by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Listo para sonar") }
    var output by remember { mutableStateOf(engine.outputName()) }
    val soundPrefs = remember {
        context.getSharedPreferences("oaxaco_sound_settings", android.content.Context.MODE_PRIVATE)
    }
    var systemVolume by remember { mutableStateOf(engine.systemVolumePercent()) }
    var boost by remember { mutableStateOf(soundPrefs.getFloat("boost", 0f)) }
    var bass by remember { mutableStateOf(soundPrefs.getFloat("bass", 15f)) }
    var virtualizerOn by remember { mutableStateOf(soundPrefs.getBoolean("virtualizer", false)) }
    var stereoBalance by remember { mutableStateOf(soundPrefs.getFloat("balance", 0f)) }
    var effectInfo by remember { mutableStateOf("Los efectos se activan al reproducir audio.") }
    var eq by remember {
        mutableStateOf(
            listOf(
                soundPrefs.getFloat("eq_0", -4f),
                soundPrefs.getFloat("eq_1", -2f),
                soundPrefs.getFloat("eq_2", 0f),
                soundPrefs.getFloat("eq_3", 1f),
                soundPrefs.getFloat("eq_4", 1f)
            )
        )
    }
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var sleepMinutes by remember { mutableStateOf(0) }
    var shuffleOn by remember { mutableStateOf(soundPrefs.getBoolean("shuffle", false)) }
    var repeatMode by remember { mutableStateOf(soundPrefs.getString("repeat", "OFF") ?: "OFF") }
    var activePreset by remember { mutableStateOf(soundPrefs.getString("preset", "MSA-9012") ?: "MSA-9012") }
    var globalEnabled by remember { mutableStateOf(soundPrefs.getBoolean("global_enabled", false)) }
    var globalStatus by remember {
        mutableStateOf(soundPrefs.getString("global_status", "Modo global desactivado") ?: "Modo global desactivado")
    }

    fun globalEqValues(): FloatArray {
        val bassTrim = ((bass - 50f) / 50f * 2f).coerceIn(-2f, 2f)
        return floatArrayOf(
            (eq[0] + bassTrim).coerceIn(-8f, 4f),
            (eq[1] + bassTrim * 0.5f).coerceIn(-8f, 4f),
            eq[2].coerceIn(-8f, 4f),
            eq[3].coerceIn(-8f, 4f),
            eq[4].coerceIn(-8f, 4f)
        )
    }

    fun sendGlobalCommand(action: String) {
        val serviceIntent = Intent(context, GlobalAudioService::class.java).apply {
            this.action = action
            putExtra(GlobalAudioService.EXTRA_EQ, globalEqValues())
        }
        if (action == GlobalAudioService.ACTION_START && Build.VERSION.SDK_INT >= 26) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }

    fun startGlobalService() {
        soundPrefs.edit().putBoolean("global_enabled", true).apply()
        globalEnabled = true
        globalStatus = "Iniciando el motor global…"
        sendGlobalCommand(GlobalAudioService.ACTION_START)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // The audio service can still run when notification permission is denied;
        // Android will show its foreground-service indicator in system UI.
        startGlobalService()
    }

    fun activateGlobal() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startGlobalService()
        }
    }

    fun deactivateGlobal() {
        soundPrefs.edit().putBoolean("global_enabled", false).apply()
        globalEnabled = false
        globalStatus = "Modo global desactivado"
        sendGlobalCommand(GlobalAudioService.ACTION_STOP)
    }

    fun startTrack(index: Int) {
        if (index !in queue.indices) return
        selectedIndex = index
        val uri = queue[index]
        selectedUri = uri
        selectedName = queryDisplayName(context, uri)
        positionMs = 0L
        durationMs = 0L
        status = "Preparando audio…"
        engine.play(
            uri = uri,
            onStarted = {
                isPlaying = true
                status = "Reproduciendo · pista ${index + 1} de ${queue.size}"
                durationMs = engine.durationMs()
                effectInfo = engine.effectStatus()
            },
            onCompleted = {
                when {
                    repeatMode == "ONE" -> startTrack(index)
                    shuffleOn && queue.size > 1 -> {
                        val candidates = queue.indices.filter { it != index }
                        startTrack(candidates.random())
                    }
                    index + 1 < queue.size -> startTrack(index + 1)
                    repeatMode == "LIST" && queue.isNotEmpty() -> startTrack(0)
                    else -> {
                        isPlaying = false
                        positionMs = durationMs
                        status = "Lista terminada"
                    }
                }
            },
            onError = { message ->
                isPlaying = false
                status = message
            }
        )
    }

    fun applyPreset(name: String, values: List<Float>, bassValue: Float, boostValue: Float, spatial: Boolean) {
        activePreset = name
        eq = values
        bass = bassValue
        boost = boostValue
        virtualizerOn = spatial
        stereoBalance = 0f
        values.forEachIndexed { index, value -> engine.setEqualizerBand(index, value) }
        engine.setBass(bassValue)
        engine.setBoost(boostValue)
        engine.setVirtualizerEnabled(spatial)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (!uris.isNullOrEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            queue = uris
            startTrack(0)
        }
    }

    LaunchedEffect(isPlaying, selectedUri) {
        while (isPlaying) {
            positionMs = engine.currentPositionMs()
            durationMs = engine.durationMs()
            delay(400)
        }
    }

    LaunchedEffect(globalEnabled, eq, bass) {
        if (globalEnabled) {
            sendGlobalCommand(GlobalAudioService.ACTION_UPDATE)
        }
    }

    LaunchedEffect(globalEnabled) {
        while (globalEnabled) {
            globalStatus = soundPrefs.getString("global_status", globalStatus) ?: globalStatus
            delay(900)
        }
    }

    LaunchedEffect(sleepMinutes) {
        val requestedMinutes = sleepMinutes
        if (requestedMinutes > 0) {
            delay(requestedMinutes * 60_000L)
            engine.pause()
            isPlaying = false
            sleepMinutes = 0
            status = "Temporizador: reproducción pausada"
        }
    }

    LaunchedEffect(boost, bass, virtualizerOn, eq, stereoBalance, activePreset, shuffleOn, repeatMode) {
        engine.setBoost(boost)
        engine.setBass(bass)
        engine.setVirtualizerEnabled(virtualizerOn)
        engine.setStereoBalance(stereoBalance)
        eq.forEachIndexed { index, value -> engine.setEqualizerBand(index, value) }
        soundPrefs.edit()
            .putFloat("boost", boost)
            .putFloat("bass", bass)
            .putBoolean("virtualizer", virtualizerOn)
            .putFloat("balance", stereoBalance)
            .putString("preset", activePreset)
            .putBoolean("shuffle", shuffleOn)
            .putString("repeat", repeatMode)
            .putFloat("eq_0", eq[0])
            .putFloat("eq_1", eq[1])
            .putFloat("eq_2", eq[2])
            .putFloat("eq_3", eq[3])
            .putFloat("eq_4", eq[4])
            .apply()
    }

    DisposableEffect(engine) {
        onDispose { engine.release() }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = ElectricBlue,
            secondary = Color(0xFF8C9EFF),
            background = Midnight,
            surface = Panel,
            onPrimary = Midnight,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Midnight, Color(0xFF101B2C), Midnight)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OAXACO", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("SOUND  /  AUDIO ENGINE", color = ElectricBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0x332EAAE8))
                            .border(1.dp, Color(0x8855C8FF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("OS", color = ElectricBlue, fontWeight = FontWeight.Black)
                    }
                }

                GlassPanel {
                    Text("SALIDA DE AUDIO", color = SoftText, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(7.dp))
                    Text(output, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Conecta la MSA-9012 desde Android > Salida multimedia. El modo global intenta procesar YouTube Music y otras apps compatibles.",
                        color = SoftText,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(7.dp))
                    SmallAction("ACTUALIZAR SALIDA") { output = engine.outputName() }
                }

                GlassPanel {
                    Text("MODO GLOBAL · YOUTUBE MUSIC", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text(
                        "Efectos para la salida multimedia de Android. Puedes usar YouTube Music y apagar la pantalla sin pagar por segundo plano.",
                        color = SoftText,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (globalEnabled) "PROCESAMIENTO SOLICITADO" else "MODO GLOBAL APAGADO", color = if (globalEnabled) ElectricBlue else SoftText, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(globalStatus, color = SoftText, fontSize = 10.sp)
                        }
                        Switch(
                            checked = globalEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) activateGlobal() else deactivateGlobal()
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    SmallAction("PERFIL MSA-9012") {
                        eq = listOf(-5f, -3f, 0f, 1f, 1f)
                        bass = 15f
                        boost = 0f
                        activePreset = "MSA-9012"
                    }
                    Text(
                        "Este perfil recorta subgrave y graves, deja margen digital y usa un limitador de picos. Puede reducir cortes por sobrecarga, pero no anula la protección eléctrica o térmica del bafle.",
                        color = SoftText,
                        fontSize = 10.sp
                    )
                }

                GlassPanel {
                    Text("REPRODUCTOR LOCAL (OPCIONAL)", color = SoftText, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        selectedName,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (queue.isEmpty()) status else "Pista ${selectedIndex + 1} / ${queue.size} · $status",
                        color = ElectricBlue,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                        onValueChange = { positionMs = it.toLong() },
                        onValueChangeFinished = { engine.seekTo(positionMs) },
                        valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                        enabled = selectedUri != null && durationMs > 0L
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatTime(positionMs), color = SoftText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        Text(formatTime(durationMs), color = SoftText, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Button(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263B55)),
                            modifier = Modifier.weight(1f)
                        ) { Text("ABRIR LISTA", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = {
                                if (isPlaying) {
                                    engine.pause()
                                    isPlaying = false
                                    status = "En pausa"
                                } else if (selectedUri != null) {
                                    engine.resume()
                                    isPlaying = true
                                    status = "Reproduciendo"
                                }
                            },
                            enabled = selectedUri != null,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Midnight, disabledContainerColor = Color(0xFF344052)),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isPlaying) "PAUSAR" else "SEGUIR", fontSize = 10.sp, fontWeight = FontWeight.Black) }
                        Button(
                            onClick = {
                                engine.pause()
                                engine.seekTo(0L)
                                isPlaying = false
                                positionMs = 0L
                                status = "Detenido · listo para reanudar"
                            },
                            enabled = selectedUri != null,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263B55)),
                            modifier = Modifier.weight(0.8f)
                        ) { Text("STOP", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallAction("ANTERIOR") {
                            if (queue.isNotEmpty()) startTrack((selectedIndex - 1).coerceAtLeast(0))
                        }
                        SmallAction("SIGUIENTE") {
                            if (queue.isNotEmpty() && selectedIndex + 1 < queue.size) startTrack(selectedIndex + 1)
                        }
                        Text("${queue.size} archivo(s) en la lista", color = SoftText, fontSize = 10.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction(if (shuffleOn) "MEZCLA: ON" else "MEZCLA: OFF") {
                            shuffleOn = !shuffleOn
                        }
                        SmallAction("REPETIR: ${repeatMode}") {
                            repeatMode = when (repeatMode) {
                                "OFF" -> "LIST"
                                "LIST" -> "ONE"
                                else -> "OFF"
                            }
                        }
                    }
                    if (isPlaying) {
                        Spacer(Modifier.height(5.dp))
                        SoundBars()
                    }
                }

                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("VOLUMEN DEL TELÉFONO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("${(systemVolume * 100).toInt()}%", color = ElectricBlue, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = systemVolume,
                        onValueChange = {
                            systemVolume = it
                            engine.setSystemVolumePercent(it)
                        },
                        valueRange = 0f..1f
                    )
                    Text("Evita el máximo si la MSA-9012 se apaga. Prueba un nivel moderado y ajusta el bafle poco a poco.", color = SoftText, fontSize = 11.sp)
                }

                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("VOLUME BOOST", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.sp)
                            Text("Solo afecta al reproductor local; no a YouTube Music", color = SoftText, fontSize = 11.sp)
                        }
                        Text("+${boost.toInt()} dB", color = ElectricBlue, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                    Slider(
                        value = boost,
                        onValueChange = {
                            boost = it
                            engine.setBoost(it)
                            activePreset = "PERSONAL"
                        },
                        valueRange = 0f..12f
                    )
                    Text("Si escuchas distorsión, reduce Boost y graves. La ganancia digital no aumenta la potencia física del bafle.", color = SoftText, fontSize = 11.sp)
                }

                GlassPanel {
                    Text("PRESSETS DE SONIDO", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.sp)
                    Text("Perfil activo: $activePreset", color = ElectricBlue, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SmallAction("SUB / BASS") {
                            applyPreset("SUB / BASS", listOf(5f, 4f, -1f, -2f, -1f), 62f, 3f, false)
                        }
                        SmallAction("VOZ") {
                            applyPreset("VOZ", listOf(-2f, 1f, 4f, 3f, 0f), 15f, 2f, false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SmallAction("POP") {
                            applyPreset("POP", listOf(2f, 2f, 0f, 2f, 3f), 35f, 3f, false)
                        }
                        SmallAction("ESPACIAL") {
                            applyPreset("ESPACIAL", listOf(0f, 1f, 0f, 1f, 1f), 25f, 2f, true)
                        }
                        SmallAction("PLANO") {
                            applyPreset("PLANO", listOf(0f, 0f, 0f, 0f, 0f), 0f, 0f, false)
                        }
                    }
                }

                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("BASS BOOST", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text("${bass.toInt()}%", color = ElectricBlue, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = bass,
                        onValueChange = {
                            bass = it
                            engine.setBass(it)
                            activePreset = "PERSONAL"
                        },
                        valueRange = 0f..100f
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("BALANCE ESTÉREO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(balanceText(stereoBalance), color = ElectricBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = stereoBalance,
                        onValueChange = {
                            stereoBalance = it
                            engine.setStereoBalance(it)
                            activePreset = "PERSONAL"
                        },
                        valueRange = -1f..1f
                    )
                    Text("CENTRO · IZQUIERDA · DERECHA", color = SoftText, fontSize = 10.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("3D / VIRTUALIZER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Efecto espacial opcional del dispositivo", color = SoftText, fontSize = 11.sp)
                        }
                        Switch(
                            checked = virtualizerOn,
                            onCheckedChange = {
                                virtualizerOn = it
                                engine.setVirtualizerEnabled(it)
                                activePreset = "PERSONAL"
                            }
                        )
                    }
                }

                GlassPanel {
                    Text("ECUALIZADOR", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.sp)
                    Text("Ajuste de 5 bandas · de -12 a +12 dB", color = SoftText, fontSize = 11.sp)
                    val labels = listOf("60 Hz · SUB", "250 Hz · LOW", "1 kHz · MID", "4 kHz · HIGH", "12 kHz · AIR")
                    labels.forEachIndexed { index, label ->
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = SoftText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                            Text(
                                "${if (eq[index] > 0) "+" else ""}${eq[index].toInt()} dB",
                                color = ElectricBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = eq[index],
                            onValueChange = { value ->
                                eq = eq.toMutableList().also { it[index] = value }
                                engine.setEqualizerBand(index, value)
                                activePreset = "PERSONAL"
                            },
                            valueRange = -12f..12f
                        )
                    }
                    SmallAction("REINICIAR ECUALIZADOR") {
                        eq = listOf(0f, 0f, 0f, 0f, 0f)
                        eq.indices.forEach { engine.setEqualizerBand(it, 0f) }
                        activePreset = "PERSONAL"
                    }
                }

                GlassPanel {
                    Text("TEMPORIZADOR DE APAGADO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        if (sleepMinutes == 0) "Sin temporizador" else "La música se pausará en $sleepMinutes minutos.",
                        color = ElectricBlue,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        SmallAction("15 MIN") { sleepMinutes = 15 }
                        SmallAction("30 MIN") { sleepMinutes = 30 }
                        SmallAction("60 MIN") { sleepMinutes = 60 }
                        SmallAction("CANCELAR") { sleepMinutes = 0 }
                    }
                }

                GlassPanel {
                    Text("COMPATIBILIDAD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(effectInfo, color = ElectricBlue, fontSize = 12.sp)
                    Text(
                        "El modo global usa la sesión de salida de Android, una función obsoleta y dependiente del fabricante. Que el motor se cree no garantiza que YouTube Music pase por él; debes comprobarlo escuchando.",
                        color = SoftText,
                        fontSize = 11.sp
                    )
                }

                Text(
                    "OAXACO SOUND  •  BUILD 0.5.0  •  SIN ROOT  •  MODO GLOBAL EXPERIMENTAL",
                    color = Color(0xFF71839B),
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun GlassPanel(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xDD1B2A40), Color(0xBB101A2A))))
            .border(1.dp, Color(0x3355C8FF), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun SmallAction(label: String, action: () -> Unit) {
    Button(
        onClick = action,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0x332D9CD3), contentColor = ElectricBlue),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    }
}

@Composable
private fun SoundBars() {
    val transition = rememberInfiniteTransition(label = "sound-bars")
    val heights = (0 until 22).map { index ->
        transition.animateFloat(
            initialValue = 7f + (index % 4) * 3f,
            targetValue = 17f + (index % 5) * 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 380 + index * 17, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar-$index"
        ).value
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(42.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEach { height ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(4.dp)
                    .height(height.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue)
            )
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    var result: String? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) result = cursor.getString(0)
            }
    }
    return result ?: uri.lastPathSegment ?: "Audio seleccionado"
}

private fun balanceText(value: Float): String = when {
    value < -0.05f -> "L ${(value * -100f).toInt()}%"
    value > 0.05f -> "R ${(value * 100f).toInt()}%"
    else -> "CENTRO"
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
