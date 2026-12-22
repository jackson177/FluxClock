package com.flux.clock.ui

import android.content.Intent
import android.hardware.*
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.flux.clock.data.Alarm
import com.flux.clock.data.Repo
import com.flux.clock.ui.theme.*
import com.journeyapps.barcodescanner.*
import kotlin.math.*

@Composable
fun Choices(title: String, items: List<String>, index: Int, change: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Txt(title, 16)
        SegmentedPill(items, index, change)
    }
}

@Composable
fun AlarmOptions(a: Alarm, edit: (Alarm) -> Unit) {
    val c = LocalContext.current
    var scan by remember { mutableStateOf(false) }
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == android.app.Activity.RESULT_OK) {
                val uri =
                    it.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                edit(a.copy(tone = uri?.toString().orEmpty()))
            }
        }
    val song =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                runCatching {
                        c.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                        edit(a.copy(tone = uri.toString()))
                    }
                    .onFailure {
                        android.widget.Toast.makeText(
                                c,
                                "Choose a local audio file with permanent access",
                                1,
                            )
                            .show()
                    }
        }
    val title =
        remember(a.tone) {
            if (a.tone.isEmpty()) "Default alarm"
            else
                runCatching {
                        val uri = Uri.parse(a.tone)
                        c.contentResolver
                            .query(uri, arrayOf("_display_name"), null, null, null)
                            ?.use { if (it.moveToFirst()) it.getString(0) else null }
                            ?: RingtoneManager.getRingtone(c, uri)?.getTitle(c)
                    }
                    .getOrNull() ?: "Custom tone"
        }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Txt("Sound  ·  $title", 17, maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FluxButton("Ringtone", null, false, Modifier.weight(1f)) {
                runCatching {
                        pick.launch(
                            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                                .putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TYPE,
                                    RingtoneManager.TYPE_ALARM,
                                )
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                .putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                    Uri.parse(a.tone),
                                )
                        )
                    }
                    .onFailure { song.launch(arrayOf("audio/*")) }
            }
            FluxButton("Song", null, false, Modifier.weight(1f)) { song.launch(arrayOf("audio/*")) }
        }
        if (a.tone.isNotEmpty())
            TextButton(onClick = { edit(a.copy(tone = "")) }) { Text("Use default alarm") }
        Txt("Volume  ·  ${a.volume}% of alarm volume", 15, color = Muted)
        Slider(
            a.volume.toFloat(),
            { edit(a.copy(volume = it.roundToInt())) },
            Modifier.semantics { contentDescription = "Alarm volume" },
            valueRange = 1f..100f,
        )
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Txt("Vibrate", 16, Modifier.weight(1f))
            FluxSwitch(a.buzz ?: Repo.vibrate) { edit(a.copy(buzz = it)) }
        }
        val times = listOf(5, 10, 15)
        Choices(
            "Snooze",
            times.map { "$it min" },
            times.indexOf(if (a.snooze == 0) Repo.snoozeMin else a.snooze),
        ) {
            edit(a.copy(snooze = times[it]))
        }
        Choices(
            "Gentle wake-up",
            listOf("Off", "18 sec", "60 sec"),
            listOf(0, 18, 60).indexOf(a.fade),
        ) {
            edit(a.copy(fade = listOf(0, 18, 60)[it]))
        }
        Choices(
            "Wake-up check",
            listOf("Off", "3 min", "5 min"),
            listOf(0, 3, 5).indexOf(a.check),
        ) {
            edit(a.copy(check = listOf(0, 3, 5)[it]))
        }
        if (a.check > 0)
            Txt("Open Flux Clock after dismissing to cancel the second ring.", 14, color = Muted)
        val modes = listOf("None", "Math", "Shake", "Scan")
        Choices("Dismiss challenge", modes, modes.indexOf(a.challenge)) {
            if (it == 3) scan = true else edit(a.copy(challenge = modes[it], code = ""))
        }
        if (a.challenge == "Scan")
            TextButton(onClick = { scan = true }) { Text("Replace saved barcode") }
        if (scan)
            Scanner({ scan = false }) {
                edit(a.copy(challenge = "Scan", code = codeDigest(it)))
                scan = false
            }
    }
}

private fun codeDigest(text: String) =
    android.util.Base64.encodeToString(
        java.security.MessageDigest.getInstance("SHA-256").digest(text.toByteArray()),
        android.util.Base64.NO_WRAP,
    )

@Composable
fun Scanner(close: () -> Unit, result: (String) -> Unit) {
    val c = LocalContext.current
    var allowed by remember {
        mutableStateOf(c.checkSelfPermission(android.Manifest.permission.CAMERA) == 0)
    }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            allowed = it
        }
    LaunchedEffect(Unit) { if (!allowed) permission.launch(android.Manifest.permission.CAMERA) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Scan a barcode or QR code") },
        text = {
            if (!allowed) Text("Allow camera access to scan.")
            else {
                val camera = remember { BarcodeView(c) }
                AndroidView(factory = { camera }, modifier = Modifier.fillMaxWidth().height(230.dp))
                val latest by rememberUpdatedState(result)
                DisposableEffect(camera) {
                    camera.decodeContinuous(
                        object : BarcodeCallback {
                            override fun barcodeResult(b: BarcodeResult) {
                                if (!b.text.isNullOrEmpty()) latest(b.text)
                            }
                        }
                    )
                    camera.resume()
                    onDispose {
                        camera.stopDecoding()
                        camera.pause()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Cancel") } },
    )
}

@Composable
fun Challenge(a: Alarm, done: () -> Unit) {
    val c = LocalContext.current
    var math by remember { mutableStateOf(a.challenge == "Math") }
    var scan by remember { mutableStateOf(a.challenge == "Scan") }
    var shakes by remember { mutableIntStateOf(0) }
    val x = remember { (11..49).random() }
    val y = remember { (5..39).random() }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    if (scan)
        Scanner({
            scan = false
            math = true
        }) {
            if (codeDigest(it) == a.code) {
                scan = false
                done()
            } else if (!wrong) {
                wrong = true
                android.widget.Toast.makeText(c, "This code doesn’t match", 0).show()
            }
        }
    if (!math && !scan) {
        DisposableEffect(Unit) {
            val sensors = requireNotNull(c.getSystemService(SensorManager::class.java))
            val listener =
                object : SensorEventListener {
                    var last = 0L

                    override fun onAccuracyChanged(s: Sensor?, i: Int) {}

                    override fun onSensorChanged(e: SensorEvent) {
                        if (
                            e.timestamp - last > 320000000L &&
                                e.values.take(3).sumOf { (it * it).toDouble() } > 410
                        ) {
                            last = e.timestamp
                            if (++shakes == 5) done()
                        }
                    }
                }
            sensors.registerListener(
                listener,
                sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
                SensorManager.SENSOR_DELAY_GAME,
            )
            onDispose { sensors.unregisterListener(listener) }
        }
    }
    if (!scan)
        AlertDialog(
            onDismissRequest = {},
            title = { Text(if (math) "Solve to dismiss" else "Shake five times") },
            text = {
                if (math)
                    OutlinedTextField(
                        answer,
                        { answer = it.filter(Char::isDigit).take(3) },
                        label = { Text("$x + $y = ?") },
                        keyboardOptions =
                            androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            ),
                    )
                else Txt("$shakes / 5", 32)
            },
            confirmButton = {
                if (math)
                    Button(onClick = done, enabled = answer.toIntOrNull() == x + y) {
                        Text("Dismiss")
                    }
                else TextButton(onClick = { math = true }) { Text("Use math instead") }
            },
        )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Wheels(state: TimePickerState) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        val military = state.is24hour
        NumberWheel(
            "Hour",
            if (military) 0 else 1,
            if (military) 23 else 12,
            if (military) state.hour else (state.hour + 11) % 12 + 1,
        ) {
            state.hour = if (military) it else it % 12 + state.hour / 12 * 12
        }
        Txt(":", 30)
        NumberWheel("Minute", 0, 59, state.minute) { state.minute = it }
        if (!military)
            NumberWheel("AM or PM", 0, 1, state.hour / 12, arrayOf("AM", "PM")) {
                state.hour = state.hour % 12 + 12 * it
            }
    }
}

@Composable
private fun NumberWheel(
    label: String,
    low: Int,
    high: Int,
    current: Int,
    labels: Array<String>? = null,
    onValue: (Int) -> Unit,
) {
    val light = Bg.luminance() > 0.5f
    AndroidView(
        modifier = Modifier.width(82.dp).height(156.dp),
        factory = { c ->
            android.widget
                .NumberPicker(
                    android.view.ContextThemeWrapper(
                        c,
                        if (light) android.R.style.Theme_Material_Light
                        else android.R.style.Theme_Material,
                    )
                )
                .apply {
                    minValue = low
                    maxValue = high
                    contentDescription = label
                    descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    if (labels != null) displayedValues = labels
                    else setFormatter { it.toString().padStart(2, '0') }
                    value = current
                }
        },
        update = { v ->
            if (v.value != current) v.value = current
            v.setOnValueChangedListener { _, _, n -> onValue(n) }
        },
    )
}
