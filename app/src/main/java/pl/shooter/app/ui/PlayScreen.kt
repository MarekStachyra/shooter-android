package pl.shooter.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.shooter.app.GameViewModel
import pl.shooter.app.R
import pl.shooter.app.game.UiState
import pl.shooter.app.vision.HitLogic
import pl.shooter.app.vision.PhoneDetector
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val HIT_WINDOW_MS = 700L
private const val COOLDOWN_MS = 900L

@Composable
fun PlayScreen(s: UiState, vm: GameViewModel) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var granted by remember { mutableStateOf(hasCamera(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }
    DisposableEffect(lifecycle) { // powrót z ustawień aplikacji
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) granted = hasCamera(context) }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    // Ekran nie gaśnie w trakcie rundy
    val window = (context as? android.app.Activity)?.window
    DisposableEffect(window) {
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    if (!granted) {
        ScreenColumn {
            Text(stringResource(R.string.camera_needed), textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 24.dp))
            BigButton(stringResource(R.string.camera_allow), { launcher.launch(Manifest.permission.CAMERA) })
            Column(Modifier.padding(top = 12.dp)) {
                SecondaryButton(stringResource(R.string.camera_settings), {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                })
            }
        }
    } else {
        Arena(s, vm)
    }
}

private fun hasCamera(c: android.content.Context) =
    ContextCompat.checkSelfPermission(c, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Arena(s: UiState, vm: GameViewModel) {
    val game = s.game ?: return
    val scope = rememberCoroutineScope()
    val lastPhoneSeen = remember { mutableLongStateOf(0L) } // SystemClock.elapsedRealtime() ostatniego telefonu w celowniku
    var phoneInSight by remember { mutableStateOf(false) }
    val laser = remember { Animatable(0f) }
    var feedback by remember { mutableStateOf<Int?>(null) }
    var detectorError by remember { mutableStateOf(false) }
    var shotJob by remember { mutableStateOf<Job?>(null) }
    var cooldownUntil by remember { mutableLongStateOf(0L) }
    val opponents = game.players.filter { it.id in game.alive && it.id != s.myId }
    var target by remember { mutableStateOf<String?>(null) }
    val chosen = opponents.firstOrNull { it.id == target } ?: opponents.firstOrNull()
    val canFire = !game.myEliminated && chosen != null

    Box(Modifier.fillMaxSize()) {
        CameraView(Modifier.fillMaxSize(), onFrame = { inSight ->
            phoneInSight = inSight
            if (inSight) lastPhoneSeen.longValue = SystemClock.elapsedRealtime()
        }, onError = { detectorError = true })
        val crosshair = if (phoneInSight) Color.Red else Color.White
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension * HitLogic.ZONE
            drawCircle(crosshair, radius = r, center = c, style = Stroke(width = 4f))
            drawLine(crosshair, Offset(c.x - r * 1.4f, c.y), Offset(c.x + r * 1.4f, c.y), strokeWidth = 3f)
            drawLine(crosshair, Offset(c.x, c.y - r * 1.4f), Offset(c.x, c.y + r * 1.4f), strokeWidth = 3f)
            if (laser.value > 0f) {
                val from = Offset(size.width / 2, size.height)
                val to = Offset(from.x + (c.x - from.x) * laser.value, from.y + (c.y - from.y) * laser.value)
                drawLine(Color(0x55FF0000), from, to, strokeWidth = 28f, cap = StrokeCap.Round)
                drawLine(Color.Red, from, to, strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(Color.White, from, to, strokeWidth = 3f, cap = StrokeCap.Round)
            }
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.play_alive, game.alive.size), color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (detectorError) MessageText("detektor")
            MessageText(s.message)
            feedback?.let { Text(stringResource(it), color = Color.White, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)) }
            if (game.myEliminated) {
                Text(stringResource(R.string.play_eliminated), color = Color.Red, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
            }
            Box(Modifier.weight(1f))
            if (opponents.size > 1 && !game.myEliminated) {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.play_target), color = Color.White, modifier = Modifier.align(Alignment.CenterVertically))
                    opponents.forEach { p ->
                        FilterChip(selected = chosen?.id == p.id, onClick = { target = p.id }, label = { Text(p.name) })
                    }
                }
            }
            BigButton(stringResource(R.string.play_fire), enabled = canFire, onClick = {
                val now = SystemClock.elapsedRealtime()
                if (now < cooldownUntil) return@BigButton
                cooldownUntil = now + COOLDOWN_MS
                val hit = now - lastPhoneSeen.longValue < HIT_WINDOW_MS
                if (hit) vm.fire(if (opponents.size > 1) chosen?.id else null)
                shotJob?.cancel()
                shotJob = scope.launch {
                    feedback = if (hit) R.string.play_hit else R.string.play_miss
                    laser.snapTo(0f)
                    laser.animateTo(1f, androidx.compose.animation.core.tween(250))
                    laser.snapTo(0f)
                    delay(1200)
                    feedback = null
                }
            })
        }
    }
}

/** Podgląd z tylnego aparatu + analiza klatek: [onFrame] dostaje true, gdy telefon jest w celowniku. */
@Composable
private fun CameraView(modifier: Modifier, onFrame: (Boolean) -> Unit, onError: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    AndroidView(factory = { previewView }, modifier = modifier)
    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        val disposed = AtomicBoolean(false)
        var provider: ProcessCameraProvider? = null
        var detector: PhoneDetector? = null // tworzony i zamykany wyłącznie na wątku analizy
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (disposed.get()) return@addListener
            val p = future.get()
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
            analysis.setAnalyzer(executor) { proxy ->
                try {
                    if (disposed.get()) return@setAnalyzer
                    val d = detector ?: PhoneDetector(context).also { detector = it }
                    val raw = proxy.toBitmap()
                    val m = Matrix().apply { postRotate(proxy.imageInfo.rotationDegrees.toFloat()) }
                    val bmp = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                    onFrame(HitLogic.isHit(d.detect(bmp), bmp.width, bmp.height))
                } catch (e: Exception) {
                    onFrame(false)
                    if (detector == null) onError() // brak/uszkodzony model detekcji
                } finally {
                    proxy.close()
                }
            }
            p.unbindAll()
            p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed.set(true)
            provider?.unbindAll()
            executor.execute { detector?.close(); detector = null } // zamknięcie po ostatniej analizie
            executor.shutdown()
        }
    }
}
