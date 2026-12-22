package com.flux.clock.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import com.flux.clock.ui.theme.*
import java.io.File
import java.util.UUID
import kotlin.math.*
import kotlinx.coroutines.*

internal data class Portrait(val file: File, val image: ImageBitmap, val zoom: Float = 1f,
                            val x: Float = 0f, val y: Float = 0f) {
    val side get() = min(image.width, image.height) / zoom
    fun move(z: Float, dx: Float = 0f, dy: Float = 0f): Portrait {
        val scaled = copy(zoom = z.coerceIn(1f, 3f))
        val hx = (image.width - scaled.side) / 2
        val hy = (image.height - scaled.side) / 2
        return scaled.copy(x = (x - dx * side).coerceIn(-hx, hx),
                           y = (y - dy * side).coerceIn(-hy, hy))
    }
}

// Keep the selected file untouched. Only the in-memory drawing surface is sampled.
private fun decode(file: File): ImageBitmap {
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val size = info.size
            val factor = max(size.width, size.height) / 2560.0
            if (factor > 1) decoder.setTargetSize(max(1, (size.width / factor).roundToInt()),
                                                  max(1, (size.height / factor).roundToInt()))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }.asImageBitmap()
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, options)
    options.inJustDecodeBounds = false
    options.inSampleSize = 1
    while (max(options.outWidth, options.outHeight) / options.inSampleSize > 2560)
        options.inSampleSize *= 2
    val source = requireNotNull(BitmapFactory.decodeFile(file.path, options))
    val exif = runCatching { ExifInterface(file.path) }.getOrNull()
    val matrix = Matrix().apply {
        when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            2 -> setScale(-1f, 1f)
            3 -> setRotate(180f)
            4 -> setScale(1f, -1f)
            5 -> { setRotate(90f); postScale(-1f, 1f) }
            6 -> setRotate(90f)
            7 -> { setRotate(-90f); postScale(-1f, 1f) }
            8 -> setRotate(-90f)
            else -> Unit
        }
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true).asImageBitmap()
}

internal class ProfileModel(app: Application) : AndroidViewModel(app) {
    private val jobs = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val folder = File(app.noBackupFilesDir, "portrait")
    private val index = android.util.AtomicFile(File(folder, "current"))
    private val resolver = app.contentResolver
    internal var visible by mutableStateOf(false)
    internal var busy by mutableStateOf(false)
    internal var error by mutableStateOf<String?>(null)
    internal var saved by mutableStateOf<Portrait?>(null)
    internal var draft by mutableStateOf<Portrait?>(null)
    init {
        work {
            val old = withContext(Dispatchers.IO) {
                folder.mkdirs()
                val fields = try { index.readFully().decodeToString().split('|') }
                    catch (_: java.io.FileNotFoundException) { emptyList() }
                folder.listFiles()?.filter { it.name.endsWith(".photo") && it.name != fields.firstOrNull() }
                    ?.forEach { it.delete() }
                if (fields.size != 4) null else {
                    val file = File(folder, fields[0])
                    Portrait(file, decode(file), fields[1].toFloat(), fields[2].toFloat(), fields[3].toFloat())
                }
            }
            saved = old
            draft = old
        }
    }
    private fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        jobs.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = "Couldn't access this photo. Try another image." }
            finally { busy = false }
        }
    }
    fun select(uri: Uri) = work {
        visible = true
        val next = withContext(Dispatchers.IO) {
            val file = File(folder, "${UUID.randomUUID()}.photo")
            try {
                require(uri.scheme == "content")
                requireNotNull(resolver.openInputStream(uri)).use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                Portrait(file, decode(file))
            } catch (e: Exception) { file.delete(); throw e }
        }
        discardDraft()
        draft = next
    }
    private fun discardDraft() {
        val temp = draft?.file ?: return
        if (temp != saved?.file) jobs.launch(Dispatchers.IO) { temp.delete() }
    }
    fun remove() { discardDraft(); draft = null; error = null }
    fun cancel() {
        if (busy) return
        discardDraft()
        draft = saved
        visible = false
        error = null
    }
    fun save() = work {
        val item = draft
        val old = saved
        withContext(Dispatchers.IO) {
            val text = item?.let { "${it.file.name}|${it.zoom}|${it.x}|${it.y}" }.orEmpty()
            val stream = index.startWrite()
            try {
                stream.write(text.toByteArray())
                index.finishWrite(stream)
            } catch (e: Exception) { index.failWrite(stream); throw e }
            if (old?.file != item?.file) old?.file?.delete()
        }
        saved = item
        visible = false
    }
    override fun onCleared() { jobs.cancel() }
}

private val LocalPortrait = staticCompositionLocalOf<ProfileModel> { error("Missing profile") }

@Composable
private fun PortraitView(item: Portrait?, modifier: Modifier) {
    Box(modifier.clip(CircleShape).background(PillBg), contentAlignment = Alignment.Center) {
        if (item == null) {
            BoxWithConstraints { Txt("F", if (maxWidth > 60.dp) 48 else 17,
                color = MaterialTheme.colorScheme.onSecondaryContainer) }
        } else Canvas(Modifier.fillMaxSize()) {
            val n = item.side.roundToInt().coerceAtLeast(1)
            fun start(axis: Int, offset: Float) = ((axis - n) / 2f + offset).roundToInt().coerceIn(0, axis - n)
            drawImage(item.image, srcOffset = IntOffset(start(item.image.width, item.x), start(item.image.height, item.y)),
                srcSize = IntSize(n, n), dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.High)
        }
    }
}

@Composable
internal fun ProfileButton() {
    val model = LocalPortrait.current
    Box(Modifier.size(48.dp).semantics { contentDescription = "Edit profile photo"; role = Role.Button }
        .bounceClick { model.visible = true }, contentAlignment = Alignment.Center) {
        Crossfade(model.saved, label = "Profile photo") {
            PortraitView(it, Modifier.size(43.dp).border(2.dp, Slate, CircleShape).padding(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileHost(owner: ComponentActivity, content: @Composable () -> Unit) {
    val model = remember(owner) { ViewModelProvider(owner)[ProfileModel::class.java] }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.select(uri)
    }
    CompositionLocalProvider(LocalPortrait provides model) { content() }
    if (!model.visible) return
    val item = model.draft
    ModalBottomSheet(onDismissRequest = model::cancel, containerColor = Surf,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
            .padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Txt("Profile photo", 26)
            Box(Modifier.size(200.dp).border(4.dp, Slate, CircleShape).padding(9.dp),
                contentAlignment = Alignment.Center) {
                PortraitView(item, Modifier.fillMaxSize().pointerInput(item?.file, model.busy) {
                    if (item != null && !model.busy) detectTransformGestures { _, pan, zoom, _ ->
                        model.draft?.let { model.draft = it.move(it.zoom * zoom, pan.x / size.width, pan.y / size.height) }
                    }
                })
                if (model.busy) CircularProgressIndicator()
            }
            model.error?.let { Txt(it, 15, color = MaterialTheme.colorScheme.error) }
            if (item != null) {
                Txt("Drag to position or pinch to zoom", 14, color = Muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ZoomOut, null, tint = Muted)
                    Slider(item.zoom, { model.draft = item.move(it) },
                        Modifier.weight(1f).semantics { contentDescription = "Photo zoom" },
                        enabled = !model.busy, valueRange = 1f..3f)
                    Icon(Icons.Rounded.ZoomIn, null, tint = Muted)
                }
            }
            FilledTonalButton(onClick = {
                try { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
                catch (_: android.content.ActivityNotFoundException) { model.error = "Photo picker unavailable." }
            }, enabled = !model.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(22.dp)) {
                Icon(Icons.Rounded.PhotoLibrary, null)
                Spacer(Modifier.width(10.dp))
                Txt(if (item == null) "Choose photo" else "Change photo", 17, color = LocalContentColor.current)
            }
            if (item != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { model.draft = item.copy(x = 0f, y = 0f, zoom = 1f) }, enabled = !model.busy) {
                    Text("Reset crop")
                }
                TextButton(onClick = model::remove, enabled = !model.busy) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = model::cancel, enabled = !model.busy, modifier = Modifier.weight(1f).heightIn(min = 50.dp)) { Text("Cancel") }
                Button(onClick = model::save, enabled = !model.busy && item != model.saved,
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp)) { Text("Save") }
            }
        }
    }
}
