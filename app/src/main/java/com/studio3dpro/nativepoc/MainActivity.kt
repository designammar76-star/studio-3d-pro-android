package com.studio3dpro.nativepoc

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.util.Locale

private val StudioGold = Color(0xFFDCBF84)
private val StudioBackground = Color(0xFF111318)
private val StudioSurface = Color(0xFF1B2028)
private val StudioText = Color(0xFFE8E9EC)
private val StudioMuted = Color(0xFFA4A9B2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val capabilities = RendererCapabilities.fromPackageManager(packageManager)
        setContent {
            RendererLabTheme {
                RendererLabScreen(capabilities = capabilities)
            }
        }
    }
}

@Composable
private fun RendererLabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = StudioGold,
            onPrimary = Color(0xFF1C1A16),
            secondary = Color(0xFFD1B57B),
            background = StudioBackground,
            surface = StudioSurface,
            onSurface = StudioText
        ),
        content = content
    )
}

@Composable
private fun RendererLabScreen(capabilities: RendererCapabilities) {
    var backend by remember { mutableStateOf(RendererBackend.OPENGL) }
    var lightingPreset by remember { mutableStateOf(LightingPreset.STUDIO) }
    var environmentIntensity by remember { mutableFloatStateOf(30_000f) }
    var environmentRotation by remember { mutableFloatStateOf(0f) }
    var exposure by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var temperature by remember { mutableFloatStateOf(0f) }
    var tint by remember { mutableFloatStateOf(0f) }
    var gradeRevision by remember { mutableIntStateOf(0) }
    var metrics by remember { mutableStateOf(FrameMetrics.EMPTY) }
    var rendererStatus by remember { mutableStateOf("تهيئة محرك العرض") }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val grade = remember(exposure, contrast, saturation, temperature, tint) {
        GradeSettings(exposure, contrast, saturation, temperature, tint)
    }
    var rendererView by remember(backend) { mutableStateOf<FilamentSurfaceView?>(null) }

    DisposableEffect(rendererView, lifecycleOwner) {
        val view = rendererView
        if (view == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> view.resumeRendering()
                    Lifecycle.Event.ON_PAUSE -> view.pauseRendering()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                view.resumeRendering()
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                view.pauseRendering()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudioBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioBackground)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "STUDIO 3D PRO",
                    color = StudioGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    "مختبر محركات العرض — E1",
                    color = StudioText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "مقارنة PBR و HDR ودرجات اللون على Android Native",
                    color = StudioMuted,
                    fontSize = 12.sp
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackendButton(
                            title = "Filament + OpenGL ES",
                            selected = backend == RendererBackend.OPENGL,
                            modifier = Modifier.weight(1f)
                        ) { backend = RendererBackend.OPENGL }
                        BackendButton(
                            title = "Filament + Vulkan",
                            selected = backend == RendererBackend.VULKAN,
                            enabled = capabilities.vulkan11Available,
                            modifier = Modifier.weight(1f)
                        ) { backend = RendererBackend.VULKAN }
                    }
                    Text(
                        text = "Vulkan: ${capabilities.vulkanVersionLabel}",
                        color = StudioMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090B0F)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    key(backend) {
                        AndroidView(
                            factory = { viewContext ->
                                FilamentSurfaceView(
                                    context = viewContext,
                                    backend = backend,
                                    initialLightingPreset = lightingPreset,
                                    initialEnvironmentIntensity = environmentIntensity,
                                    initialEnvironmentRotation = environmentRotation,
                                    initialGrade = grade,
                                    initialGradeRevision = gradeRevision,
                                    onMetrics = { metrics = it },
                                    onStatus = { rendererStatus = it }
                                ).also { rendererView = it }
                            },
                            modifier = Modifier.fillMaxSize(),
                            update = { view ->
                                view.updateLighting(lightingPreset, environmentIntensity, environmentRotation)
                                view.updateColorGrade(grade, gradeRevision)
                            },
                            onRelease = { view ->
                                view.dispose()
                                if (rendererView === view) rendererView = null
                            }
                        )
                    }
                    Text(
                        text = rendererStatus,
                        color = StudioGold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    title = "FPS تقديري",
                    value = if (metrics.fps > 0f) String.format(Locale.US, "%.1f", metrics.fps) else "—",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "P95 frame",
                    value = if (metrics.p95FrameMs > 0f) String.format(Locale.US, "%.1f ms", metrics.p95FrameMs) else "—",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "أول إطار",
                    value = if (metrics.firstFrameMs > 0f) String.format(Locale.US, "%.0f ms", metrics.firstFrameMs) else "—",
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "قياسات CPU-side من Choreographer فقط؛ ليست قياس GPU أو اختبار أداء مستدام.",
                color = StudioMuted,
                fontSize = 10.sp
            )

            ControlCard(title = "الإضاءة والبيئة") {
                Text("إعداد الإضاءة", color = StudioMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LightingPreset.values().forEach { preset ->
                        PresetButton(
                            title = preset.title,
                            selected = preset == lightingPreset,
                            modifier = Modifier.weight(1f)
                        ) { lightingPreset = preset }
                    }
                }
                ValueSlider(
                    title = "شدة بيئة HDR",
                    value = environmentIntensity,
                    range = 2_000f..60_000f,
                    display = String.format(Locale.US, "%.0f", environmentIntensity),
                    onValueChange = { environmentIntensity = it }
                )
                ValueSlider(
                    title = "دوران بيئة HDR",
                    value = environmentRotation,
                    range = 0f..360f,
                    display = String.format(Locale.US, "%.0f°", environmentRotation),
                    onValueChange = { environmentRotation = it }
                )
            }

            ControlCard(title = "إدارة اللون") {
                ValueSlider(
                    title = "Exposure (EV)",
                    value = exposure,
                    range = -2f..2f,
                    display = String.format(Locale.US, "%.2f", exposure),
                    onValueChange = { exposure = it },
                    onValueChangeFinished = { gradeRevision++ }
                )
                ValueSlider(
                    title = "Contrast",
                    value = contrast,
                    range = 0.5f..1.5f,
                    display = String.format(Locale.US, "%.2f", contrast),
                    onValueChange = { contrast = it },
                    onValueChangeFinished = { gradeRevision++ }
                )
                ValueSlider(
                    title = "Saturation",
                    value = saturation,
                    range = 0f..2f,
                    display = String.format(Locale.US, "%.2f", saturation),
                    onValueChange = { saturation = it },
                    onValueChangeFinished = { gradeRevision++ }
                )
                ValueSlider(
                    title = "White balance — Temperature",
                    value = temperature,
                    range = -1f..1f,
                    display = String.format(Locale.US, "%.2f", temperature),
                    onValueChange = { temperature = it },
                    onValueChangeFinished = { gradeRevision++ }
                )
                ValueSlider(
                    title = "White balance — Tint",
                    value = tint,
                    range = -1f..1f,
                    display = String.format(Locale.US, "%.2f", tint),
                    onValueChange = { tint = it },
                    onValueChangeFinished = { gradeRevision++ }
                )
                Button(
                    onClick = {
                        exposure = 0f
                        contrast = 1f
                        saturation = 1f
                        temperature = 0f
                        tint = 0f
                        gradeRevision++
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioGold,
                        contentColor = Color(0xFF1C1A16)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إعادة ضبط اللون")
                }
            }

            Text(
                "هذه نسخة إثبات تقنية E1 وليست واجهة المنتج النهائية. الاختبار البصري على الجهاز الفعلي مطلوب قبل اعتماد المحرك.",
                color = StudioMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun BackendButton(
    title: String,
    selected: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) StudioGold else Color(0xFF303640),
            contentColor = if (selected) Color(0xFF191A1C) else StudioText,
            disabledContainerColor = Color(0xFF272B32),
            disabledContentColor = StudioMuted
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)
    ) {
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PresetButton(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) StudioGold else Color(0xFF303640),
            contentColor = if (selected) Color(0xFF191A1C) else StudioText
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp)
    ) {
        Text(title, fontSize = 10.sp)
    }
}

@Composable
private fun ControlCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = StudioGold, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun ValueSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = StudioMuted, fontSize = 12.sp)
            Text(display, color = StudioGold, fontSize = 12.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            onValueChangeFinished = onValueChangeFinished
        )
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, color = StudioMuted, fontSize = 10.sp)
            Text(value, color = StudioGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

data class RendererCapabilities(
    val vulkanVersionCode: Int,
    val vulkanVersionLabel: String,
    val vulkan11Available: Boolean
) {
    companion object {
        fun fromPackageManager(packageManager: PackageManager): RendererCapabilities {
            val featureName = "android.hardware.vulkan.version"
            val feature = packageManager.systemAvailableFeatures.firstOrNull { it.name == featureName }
            val version = feature?.version ?: 0
            val major = (version ushr 22) and 0x3ff
            val minor = (version ushr 12) and 0x3ff
            val patch = version and 0xfff
            val label = if (version == 0) "غير متاح/غير مُعلن" else "$major.$minor.$patch"
            return RendererCapabilities(
                vulkanVersionCode = version,
                vulkanVersionLabel = label,
                vulkan11Available = supportsVulkan11(version)
            )
        }

        /** Android encodes Vulkan API version as major[31:22], minor[21:12], patch[11:0]. */
        fun supportsVulkan11(encodedVersion: Int): Boolean {
            if (encodedVersion <= 0) return false
            val major = (encodedVersion ushr 22) and 0x3ff
            val minor = (encodedVersion ushr 12) and 0x3ff
            return major > 1 || (major == 1 && minor >= 1)
        }
    }
}

enum class RendererBackend(val label: String) {
    OPENGL("OpenGL ES"),
    VULKAN("Vulkan")
}

enum class LightingPreset(val title: String) {
    STUDIO("Studio"),
    SUNSET("Sunset"),
    SHOWROOM("Showroom"),
    DRAMATIC("Dramatic")
}

data class GradeSettings(
    val exposure: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val temperature: Float = 0f,
    val tint: Float = 0f
)

data class FrameMetrics(
    val fps: Float,
    val p95FrameMs: Float,
    val firstFrameMs: Float
) {
    companion object {
        val EMPTY = FrameMetrics(0f, 0f, 0f)
    }
}
