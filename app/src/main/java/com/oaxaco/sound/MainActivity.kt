package com.oaxaco.sound

import android.net.Uri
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

private val Midnight = Color(0xFF080C14)
private val Panel = Color(0xCC151F30)
private val ElectricBlue = Color(0xFF55C8FF)
private val SoftText = Color(0xFFA9B7CA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OaxacoSoundApp()
        }
    }
}

@Composable
private fun OaxacoSoundApp() {
    val context = LocalContext.current
    val engine = remember { SoundEngine(context) }

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("Todavía no has elegido música") }
    var isPlaying by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Listo para sonar") }
    var output by remember { mutableStateOf(engine.outputName()) }
    var systemVolume by remember { mutableStateOf(engine.systemVolumePercent()) }
    var boost by remember { mutableStateOf(4f) }
    var bass by remember { mutableStateOf(35f) }
    var virtualizerOn by remember { mutableStateOf(false) }
    var effectInfo by remember { mutableStateOf("Los efectos se activan al reproducir audio.") }
    var eq by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f, 0f)) }

    DisposableEffect(engine) {
        onDispose { engine.release() }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedUri = uri
            selectedName = queryDisplayName(context, uri)
            status = "Preparando audio…"
            engine.play(
                uri = uri,
                onStarted = {
                    isPlaying = true
                    status = "Reproduciendo"
                    effectInfo = engine.effectStatus()
                },
                onCompleted = {
                    isPlaying = false
                    status = "Reproducción terminada"
                },
                onError = { message ->
                    isPlaying = false
                    status = message
                }
            )
        }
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
                .background(
                    Brush.verticalGradient(
                        listOf(Midnight, Color(0xFF101B2C), Midnight)
                    )
                )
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
                        Text(
                            "OAXACO",
                            color = Color.White,
                            fontSize = 29.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.sp
                        )
                        Text(
                            "SOUND  /  AUDIO ENGINE",
                            color = ElectricBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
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
                        "La conexión Bluetooth se elige desde el panel rápido de Android > Salida multimedia.",
                        color = SoftText,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(7.dp))
                    SmallAction("ACTUALIZAR SALIDA") {
                        output = engine.outputName()
                    }
                }

                GlassPanel {
                    Text("REPRODUCTOR", color = SoftText, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        selectedName,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(status, color = ElectricBlue, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263B55)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ELEGIR AUDIO", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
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
                        ) {
                            Text(if (isPlaying) "PAUSAR" else "REANUDAR", fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    if (isPlaying) {
                        Spacer(Modifier.height(7.dp))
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
                    Text("Llega hasta el máximo permitido por Android.", color = SoftText, fontSize = 11.sp)
                    SmallAction("PONER AL MÁXIMO") {
                        systemVolume = 1f
                        engine.setSystemVolumePercent(1f)
                    }
                }

                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("VOLUME BOOST", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.sp)
                            Text("Refuerzo digital del reproductor OAXACO", color = SoftText, fontSize = 11.sp)
                        }
                        Text("+${boost.toInt()} dB", color = ElectricBlue, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                    Slider(
                        value = boost,
                        onValueChange = {
                            boost = it
                            engine.setBoost(it)
                        },
                        valueRange = 0f..12f
                    )
                    Text(
                        "Más ganancia puede distorsionar el audio. Empieza bajo y aumenta gradualmente.",
                        color = SoftText,
                        fontSize = 11.sp
                    )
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
                        },
                        valueRange = 0f..100f
                    )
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
                            },
                            valueRange = -12f..12f
                        )
                    }
                    SmallAction("REINICIAR ECUALIZADOR") {
                        eq = listOf(0f, 0f, 0f, 0f, 0f)
                        eq.indices.forEach { engine.setEqualizerBand(it, 0f) }
                    }
                }

                GlassPanel {
                    Text("COMPATIBILIDAD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(effectInfo, color = ElectricBlue, fontSize = 12.sp)
                    Text(
                        "Los efectos dependen de Android, del fabricante y de la salida Bluetooth. Si no están disponibles, la app no puede activarlos a la fuerza.",
                        color = SoftText,
                        fontSize = 11.sp
                    )
                }

                Text(
                    "OAXACO SOUND  •  BUILD 0.1.0  •  SIN ROOT",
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
    ) {
        content()
    }
}

@Composable
private fun SmallAction(label: String, action: () -> Unit) {
    Button(
        onClick = action,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0x332D9CD3), contentColor = ElectricBlue),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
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
                if (cursor.moveToFirst()) {
                    result = cursor.getString(0)
                }
            }
    }
    return result ?: uri.lastPathSegment ?: "Audio seleccionado"
}
