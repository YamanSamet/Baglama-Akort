package com.tel.baglama

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onPause() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(
                colorScheme = if (dark) darkColorScheme(
                    primary = Color(0xFFB5C7F1),
                    onPrimary = Color(0xFF182947),
                    background = Color(0xFF141519),
                    onBackground = Color(0xFFF1F1F4),
                    surface = Color(0xFF1D1E24),
                    onSurface = Color(0xFFF1F1F4),
                    surfaceContainerHigh = Color(0xFF27282F),
                    onSurfaceVariant = Color(0xFF999BA6),
                    outlineVariant = Color(0xFF363840)
                ) else lightColorScheme(
                    primary = Color(0xFF47679F),
                    onPrimary = Color.White,
                    background = Color(0xFFFAFAFC),
                    onBackground = Color(0xFF202127),
                    surface = Color.White,
                    onSurface = Color(0xFF202127),
                    surfaceContainerHigh = Color(0xFFEEEFF4),
                    onSurfaceVariant = Color(0xFF787A87),
                    outlineVariant = Color(0xFFD9DAE2)
                )
            ) { TunerApp(lifecycle) }
        }
    }
}

@Composable
private fun TunerApp(lifecycle: Lifecycle) {
    val context = LocalContext.current
    val microphone = remember { MicrophoneTuner() }
    val referencePlayer = remember { ReferencePlayer(context) }
    var referenceNote by rememberSaveable { mutableIntStateOf(9) }
    var referencePlaying by remember { mutableStateOf(false) }
    var referenceError by remember { mutableStateOf<String?>(null) }
    val referenceMidi = ReferenceTone.midi(referenceNote)
    var permission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED)
    }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var pitch by remember { mutableStateOf<Pitch?>(null) }
    var microphoneError by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permission = granted
        permissionDenied = !granted
    }
    LaunchedEffect(Unit) {
        if (!permission && !permissionRequested) {
            permissionRequested = true
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    permission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (permission) permissionDenied = false
                    microphoneError = false
                    resumed = true
                }
                Lifecycle.Event.ON_PAUSE -> {
                    resumed = false
                    microphone.stop()
                    referencePlayer.stop()
                    referencePlaying = false
                    pitch = null
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            microphone.close()
            referencePlayer.close()
        }
    }
    LaunchedEffect(permission, resumed, microphoneError, referencePlaying) {
        pitch = null
        microphone.stop()
        if (permission && resumed && !microphoneError && !referencePlaying) {
            // Also protects manual stops and interrupted playback from speaker feedback.
            delay(250)
            val smoothing = PitchSmoother()
            try {
                microphone.start(
                    onPitch = { detected -> pitch = smoothing.update(detected, SystemClock.elapsedRealtime()) },
                    onError = { microphoneError = true }
                )
                awaitCancellation()
            } finally {
                microphone.stop()
            }
        }
    }

    fun playReference(midi: Int) {
        microphone.stop()
        pitch = null
        referencePlaying = true
        referenceError = null
        referencePlayer.play(midi) { error ->
            referencePlaying = false
            referenceError = error
        }
    }

    val midi = if (referencePlaying) referenceMidi else pitch?.let { Notes.closestMidi(it.frequency) }
    val frequency = if (referencePlaying) Notes.frequency(referenceMidi) else pitch?.frequency
    val cents = if (referencePlaying) null else pitch?.let { Notes.cents(it.frequency, midi!!) }
    val colors = MaterialTheme.colorScheme
    val indicator by animateColorAsState(
        if (referencePlaying || (cents != null && abs(cents) <= 3)) colors.primary else colors.onSurface,
        tween(150), label = "tuningColor"
    )

    Surface(Modifier.fillMaxSize(), color = colors.background) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val availableHeight = maxHeight
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = availableHeight).padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Bağlama Akort", fontSize = 18.sp, lineHeight = 24.sp,
                    fontWeight = FontWeight.Medium, letterSpacing = (-0.4).sp,
                    color = colors.onSurface,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Spacer(Modifier.weight(1f))
                Column(
                    Modifier.widthIn(max = 400.dp).fillMaxWidth().padding(vertical = 44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clearAndSetSemantics {
                            contentDescription = midi?.let { "${Notes.name(it)}, ${Notes.octave(it)}. oktav" } ?: "Ses bekleniyor"
                        }
                    ) {
                        Text(
                            midi?.let { Notes.name(it) } ?: "—",
                            fontSize = 104.sp, lineHeight = 124.sp,
                            fontWeight = FontWeight.Light, letterSpacing = (-5).sp,
                            color = indicator
                        )
                        if (midi != null) Text(
                            Notes.octave(midi).toString(), fontSize = 23.sp, lineHeight = 30.sp,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp, top = 52.dp)
                        )
                    }
                    Text(
                        frequency?.let { String.format(Locale.forLanguageTag("tr"), "%.1f Hz", it) } ?: "— Hz",
                        fontSize = 17.sp, lineHeight = 24.sp, color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(Modifier.height(48.dp))
                    CentScale(cents, indicator)
                    Text(
                        cents?.let { String.format(Locale.forLanguageTag("tr"), "%+.0f cent", it) } ?: "— cent",
                        fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium,
                        color = if (cents == null) colors.onSurfaceVariant else indicator,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    if (microphoneError) Text(
                        "Mikrofon kullanılamıyor", fontSize = 13.sp, color = colors.error,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                ReferenceControls(
                    note = referenceNote, playing = referencePlaying,
                    onNote = { note ->
                        referenceNote = note
                        if (referencePlaying) playReference(ReferenceTone.midi(note))
                    },
                    onPlay = {
                        if (referencePlaying) {
                            referencePlayer.stop()
                            referencePlaying = false
                        } else {
                            playReference(referenceMidi)
                        }
                    }
                )
                referenceError?.let {
                    Text(it, fontSize = 12.sp, color = colors.error, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Shown only if the required Android permission is denied, never during normal tuning.
    if (permissionDenied) AlertDialog(
        onDismissRequest = { permissionDenied = false },
        title = { Text("Mikrofon izni gerekli") },
        text = { Text("Akort için mikrofon izni ver.") },
        confirmButton = {
            TextButton(onClick = {
                permissionDenied = false
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
            }) { Text("İzni aç") }
        },
        dismissButton = {
            TextButton(onClick = { permissionDenied = false }) { Text("Sesle kullan") }
        }
    )
}

@Composable
private fun ReferenceControls(
    note: Int, playing: Boolean,
    onNote: (Int) -> Unit, onPlay: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var notesOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp), color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                TextButton(
                    onClick = { notesOpen = true },
                    modifier = Modifier.semantics { contentDescription = "Örnek ses notası: ${Notes.name(note)}" }
                ) { Text("${Notes.name(note)}  ▾", fontSize = 15.sp, color = colors.onSurface) }
                DropdownMenu(expanded = notesOpen, onDismissRequest = { notesOpen = false }, modifier = Modifier.heightIn(max = 340.dp)) {
                    for (index in 0..11) DropdownMenuItem(
                        text = { Text(Notes.name(index), color = if (note == index) colors.primary else colors.onSurface) },
                        onClick = { notesOpen = false; onNote(index) }
                    )
                }
            }
            Text(
                String.format(Locale.forLanguageTag("tr"), "%.1f Hz", Notes.frequency(ReferenceTone.midi(note))),
                fontSize = 13.sp, color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = onPlay,
                modifier = Modifier.semantics {
                    contentDescription = if (playing) "Örnek sesi durdur" else "${Notes.name(note)} örnek sesini dinle"
                }
            ) {
                Canvas(Modifier.size(24.dp)) {
                    val u = size.minDimension / 24f
                    if (playing) {
                        drawRoundRect(
                            colors.primary, Offset(5 * u, 5 * u),
                            androidx.compose.ui.geometry.Size(14 * u, 14 * u),
                            androidx.compose.ui.geometry.CornerRadius(2 * u)
                        )
                    } else {
                        val path = Path().apply {
                            moveTo(3 * u, 9 * u); lineTo(7 * u, 9 * u)
                            lineTo(12 * u, 5 * u); lineTo(12 * u, 19 * u)
                            lineTo(7 * u, 15 * u); lineTo(3 * u, 15 * u); close()
                        }
                        drawPath(path, colors.primary, style = Stroke(1.7f * u))
                        drawArc(
                            colors.primary, -50f, 100f, false, Offset(11 * u, 5 * u),
                            androidx.compose.ui.geometry.Size(10 * u, 14 * u),
                            style = Stroke(1.7f * u, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CentScale(cents: Double?, indicator: Color) {
    val colors = MaterialTheme.colorScheme
    val position by animateFloatAsState((cents ?: 0.0).toFloat(), tween(110), label = "centPosition")
    Column(Modifier.fillMaxWidth().clearAndSetSemantics {
        contentDescription = cents?.let { "Akort sapması ${it.toInt()} cent" } ?: "Akort sapması bekleniyor"
    }) {
        Canvas(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 12.dp)) {
            val centerY = size.height * 0.5f
            for (tick in -10..10) {
                val x = size.width * (tick + 10) / 20f
                val halfHeight = when {
                    tick == 0 -> 17.dp.toPx()
                    tick % 5 == 0 -> 12.dp.toPx()
                    else -> 5.dp.toPx()
                }
                drawLine(
                    if (tick == 0) colors.onSurfaceVariant else colors.outlineVariant,
                    Offset(x, centerY - halfHeight), Offset(x, centerY + halfHeight),
                    1.5.dp.toPx(), StrokeCap.Round
                )
            }
            if (cents != null) {
                val x = size.width * (position.coerceIn(-50f, 50f) + 50f) / 100f
                drawLine(
                    indicator, Offset(x, centerY - 24.dp.toPx()), Offset(x, centerY + 24.dp.toPx()),
                    3.dp.toPx(), StrokeCap.Round
                )
                drawCircle(indicator, 3.dp.toPx(), Offset(x, centerY - 27.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("−50", "0", "+50").forEach {
                Text(it, fontSize = 11.sp, lineHeight = 16.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}
