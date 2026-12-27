package com.studio3dpro.nativepoc

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale

private val StudioBackground = Color(0xFF090D12)
private val StudioSurface = Color(0xFF171C24)
private val StudioSurfaceRaised = Color(0xFF202631)
private val StudioStroke = Color(0xFF2B333F)
private val StudioRed = Color(0xFFE53935)
private val StudioText = Color(0xFFF4F5F7)
private val StudioMuted = Color(0xFF929BA8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val capabilities = RendererCapabilities.fromPackageManager(packageManager)
        setContent {
            StudioNativeTheme {
                StudioEditorScreen(capabilities = capabilities)
            }
        }
    }
}

@Composable
private fun StudioNativeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = StudioRed,
            onPrimary = Color.White,
            secondary = Color(0xFFFF7772),
            background = StudioBackground,
            surface = StudioSurface,
            surfaceVariant = StudioSurfaceRaised,
            onSurface = StudioText,
            onSurfaceVariant = StudioMuted
        ),
        content = content
    )
}

private enum class EditorSection(val title: String, val symbol: String) {
    SCENE("المشهد", "◇"),
    INSPECTOR("الخصائص", "☷"),
    LIGHTING("الإضاءة", "☼"),
    COLOR("الألوان", "◐"),
    PERFORMANCE("الأداء", "⌁")
}

@Composable
fun FilamentEditorContent() {
    val context = LocalContext.current
    val capabilities = remember(context) {
        RendererCapabilities.fromPackageManager(context.packageManager)
    }
    StudioEditorScreen(capabilities = capabilities, embedded = true)
}

@Composable
private fun StudioEditorScreen(
    capabilities: RendererCapabilities,
    embedded: Boolean = false
) {
    var backend by remember { mutableStateOf(RendererBackend.OPENGL) }
    var lightingPreset by remember { mutableStateOf(LightingPreset.STUDIO) }
    var environmentIntensity by remember { mutableFloatStateOf(30_000f) }
    var environmentRotation by remember { mutableFloatStateOf(0f) }
    var lightingRig by remember { mutableStateOf(LightingRigSettings()) }
    var gradeSettings by remember { mutableStateOf(GradeSettings()) }
    var activeGradePreset by remember { mutableStateOf<ColorGradePreset?>(ColorGradePreset.NATURAL) }
    var gradeRevision by remember { mutableIntStateOf(0) }
    var metrics by remember { mutableStateOf(FrameMetrics.EMPTY) }
    var rendererStatus by remember { mutableStateOf("تهيئة محرك العرض") }
    var selectedEntityName by remember { mutableStateOf("") }
    var selectedEntityHasTransform by remember { mutableStateOf(false) }
    var transformEdit by remember { mutableStateOf(TransformEdit()) }
    var committedTransformEdit by remember { mutableStateOf(TransformEdit()) }
    var transformHistory by remember { mutableStateOf(TransformHistory()) }
    var selectedSection by remember { mutableStateOf(EditorSection.SCENE) }
    var backendMenuExpanded by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val grade = gradeSettings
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = StudioBackground,
        bottomBar = {
            NavigationBar(
                containerColor = StudioSurface,
                contentColor = StudioText,
                tonalElevation = 0.dp
            ) {
                EditorSection.values().forEach { section ->
                    NavigationBarItem(
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                        icon = {
                            Text(
                                text = section.symbol,
                                fontSize = 20.sp,
                                fontWeight = if (selectedSection == section) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        label = { Text(section.title, fontSize = 10.sp, maxLines = 1) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(StudioBackground)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!embedded) StudioTopBar(
                backend = backend,
                menuExpanded = backendMenuExpanded,
                onBackendMenu = { backendMenuExpanded = true },
                onDismissMenu = { backendMenuExpanded = false },
                onSelectOpenGl = {
                    backend = RendererBackend.OPENGL
                    backendMenuExpanded = false
                },
                onSelectVulkan = {
                    backend = RendererBackend.VULKAN
                    backendMenuExpanded = false
                },
                vulkanEnabled = capabilities.vulkan11Available,
                vulkanLabel = capabilities.vulkanVersionLabel
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF05080D))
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
                                onStatus = { rendererStatus = it },
                                onSelection = { name, hasTransform ->
                                    selectedEntityName = name.orEmpty()
                                    selectedEntityHasTransform = hasTransform
                                    transformEdit = TransformEdit()
                                    committedTransformEdit = TransformEdit()
                                    transformHistory = TransformHistory()
                                    if (name != null) selectedSection = EditorSection.INSPECTOR
                                }
                            ).also { rendererView = it }
                        },
                        modifier = Modifier.fillMaxSize(),
                        update = { view ->
                            view.updateLighting(lightingPreset, environmentIntensity, environmentRotation, lightingRig)
                            view.updateColorGrade(grade, gradeRevision)
                            view.updateSelectedTransform(transformEdit)
                        },
                        onRelease = { view ->
                            view.dispose()
                            if (rendererView === view) rendererView = null
                        }
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    color = Color(0xD9161B22),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, StudioStroke)
                ) {
                    Text(
                        "PBR  •  HDRI",
                        color = StudioText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    color = Color(0xD9161B22),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, StudioStroke)
                ) {
                    Text(
                        backend.label,
                        color = StudioRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                    color = Color(0xD9161B22),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        "اسحب للتدوير  •  قرّب بإصبعين",
                        color = StudioText,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    color = Color(0xD9161B22),
                    shape = CircleShape
                ) {
                    Text(
                        if (metrics.fps > 0f) String.format(Locale.US, "%.0f FPS", metrics.fps) else "3D",
                        color = StudioRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 154.dp, max = 218.dp),
                color = StudioSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StudioStroke)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedSection.title, color = StudioText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            rendererStatus,
                            color = if (rendererStatus.startsWith("تعذر") || rendererStatus.startsWith("توقف")) StudioRed else StudioMuted,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = 12.dp)
                        )
                    }

                    when (selectedSection) {
                        EditorSection.SCENE -> ScenePanel(
                            onOpenLighting = { selectedSection = EditorSection.LIGHTING }
                        )
                        EditorSection.INSPECTOR -> InspectorPanel(
                            selectedEntityName = selectedEntityName,
                            hasTransform = selectedEntityHasTransform,
                            edit = transformEdit,
                            canUndo = transformHistory.canUndo,
                            canRedo = transformHistory.canRedo,
                            onEditChange = { transformEdit = it },
                            onEditChangeFinished = { completedEdit ->
                                transformHistory = transformHistory.record(
                                    committedTransformEdit,
                                    completedEdit
                                )
                                committedTransformEdit = completedEdit
                            },
                            onUndo = {
                                transformHistory.undo()?.let { transition ->
                                    transformHistory = transition.history
                                    transformEdit = transition.edit
                                    committedTransformEdit = transition.edit
                                }
                            },
                            onRedo = {
                                transformHistory.redo()?.let { transition ->
                                    transformHistory = transition.history
                                    transformEdit = transition.edit
                                    committedTransformEdit = transition.edit
                                }
                            },
                            onClearSelection = {
                                rendererView?.clearSelection()
                                selectedEntityName = ""
                                selectedEntityHasTransform = false
                                transformEdit = TransformEdit()
                                committedTransformEdit = TransformEdit()
                                transformHistory = TransformHistory()
                            }
                        )
                        EditorSection.LIGHTING -> LightingPanel(
                            preset = lightingPreset,
                            onPresetChange = { lightingPreset = it },
                            intensity = environmentIntensity,
                            onIntensityChange = { environmentIntensity = it },
                            rotation = environmentRotation,
                            onRotationChange = { environmentRotation = it },
                            rig = lightingRig,
                            onRigChange = { lightingRig = it }
                        )
                        EditorSection.COLOR -> ColorPanel(
                            settings = gradeSettings,
                            selectedPreset = activeGradePreset,
                            onSettingsChange = {
                                gradeSettings = it
                                activeGradePreset = null
                            },
                            onPresetSelected = { preset ->
                                gradeSettings = preset.settings
                                activeGradePreset = preset
                                gradeRevision++
                            },
                            onGradeChangeFinished = { gradeRevision++ },
                            onReset = {
                                gradeSettings = GradeSettings()
                                activeGradePreset = ColorGradePreset.NATURAL
                                gradeRevision++
                            }
                        )
                        EditorSection.PERFORMANCE -> PerformancePanel(
                            backend = backend,
                            onBackendChange = { backend = it },
                            capabilities = capabilities,
                            metrics = metrics
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun StudioTopBar(
    backend: RendererBackend,
    menuExpanded: Boolean,
    onBackendMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onSelectOpenGl: () -> Unit,
    onSelectVulkan: () -> Unit,
    vulkanEnabled: Boolean,
    vulkanLabel: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(54.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = StudioRed, shape = RoundedCornerShape(11.dp), modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text("3D", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 10.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text("Studio 3D Pro", color = StudioText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("محرر المشهد ثلاثي الأبعاد", color = StudioMuted, fontSize = 10.sp)
        }
        Box {
            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackendMenu)
                    .semantics { contentDescription = "اختيار محرك العرض" },
                color = StudioSurfaceRaised,
                shape = CircleShape,
                border = BorderStroke(1.dp, StudioStroke)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("⋮", color = StudioText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = onDismissMenu) {
                DropdownMenuItem(
                    text = { Text("Filament + OpenGL ES") },
                    onClick = onSelectOpenGl,
                    trailingIcon = { if (backend == RendererBackend.OPENGL) Text("✓", color = StudioRed) }
                )
                DropdownMenuItem(
                    text = { Text("Filament + Vulkan (" + vulkanLabel + ")") },
                    onClick = onSelectVulkan,
                    enabled = vulkanEnabled,
                    trailingIcon = { if (backend == RendererBackend.VULKAN) Text("✓", color = StudioRed) }
                )
            }
        }
    }
}

@Composable
private fun ScenePanel(onOpenLighting: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("مشهد معايرة الخامات", color = StudioText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "خمسة نماذج PBR لاختبار المعدن والخشونة والانعكاسات.",
                color = StudioMuted,
                fontSize = 10.sp,
                maxLines = 2
            )
            Text("استكشف المشهد باللمس والتكبير بإصبعين.", color = StudioMuted, fontSize = 10.sp)
        }
        Button(
            onClick = onOpenLighting,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StudioRed, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("الإضاءة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InspectorPanel(
    selectedEntityName: String,
    hasTransform: Boolean,
    edit: TransformEdit,
    canUndo: Boolean,
    canRedo: Boolean,
    onEditChange: (TransformEdit) -> Unit,
    onEditChangeFinished: (TransformEdit) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearSelection: () -> Unit
) {
    val latestEdit by rememberUpdatedState(edit)
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (selectedEntityName.isBlank()) {
            Text(
                "لا يوجد عنصر محدد",
                color = StudioText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "المس على مجسم داخل نافذة العرض لتحديده وقراءة خصائصه.",
                color = StudioMuted,
                fontSize = 10.sp
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("العنصر المحدد", color = StudioMuted, fontSize = 10.sp)
                    Text(
                        selectedEntityName,
                        color = StudioText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Text(
                    "محدد",
                    color = StudioRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioRed.copy(alpha = 0.12f))
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                )
            }

            if (hasTransform) {
                Text(
                    "الموقع المحلي",
                    color = StudioMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                CompactSlider(
                    "الموقع X",
                    edit.x,
                    -2f..2f,
                    String.format(Locale.US, "%+.2f", edit.x),
                    { onEditChange(edit.copy(x = it)) },
                    { onEditChangeFinished(latestEdit) }
                )
                CompactSlider(
                    "الموقع Y",
                    edit.y,
                    -2f..2f,
                    String.format(Locale.US, "%+.2f", edit.y),
                    { onEditChange(edit.copy(y = it)) },
                    { onEditChangeFinished(latestEdit) }
                )
                CompactSlider(
                    "الموقع Z",
                    edit.z,
                    -2f..2f,
                    String.format(Locale.US, "%+.2f", edit.z),
                    { onEditChange(edit.copy(z = it)) },
                    { onEditChangeFinished(latestEdit) }
                )

                Text(
                    "الدوران المحلي",
                    color = StudioMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                CompactSlider(
                    "الدوران X",
                    edit.rotationXDegrees,
                    -180f..180f,
                    String.format(Locale.US, "%+.0f°", edit.rotationXDegrees),
                    { onEditChange(edit.copy(rotationXDegrees = it)) },
                    { onEditChangeFinished(latestEdit) }
                )
                CompactSlider(
                    "الدوران Y",
                    edit.rotationYDegrees,
                    -180f..180f,
                    String.format(Locale.US, "%+.0f°", edit.rotationYDegrees),
                    { onEditChange(edit.copy(rotationYDegrees = it)) },
                    { onEditChangeFinished(latestEdit) }
                )
                CompactSlider(
                    "الدوران Z",
                    edit.rotationZDegrees,
                    -180f..180f,
                    String.format(Locale.US, "%+.0f°", edit.rotationZDegrees),
                    { onEditChange(edit.copy(rotationZDegrees = it)) },
                    { onEditChangeFinished(latestEdit) }
                )

                Text(
                    "المقياس",
                    color = StudioMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                CompactSlider(
                    "الحجم X",
                    edit.scaleX,
                    0.25f..3f,
                    String.format(Locale.US, "%.2f×", edit.scaleX),
                    { onEditChange(edit.copy(scaleX = it)) },
                    { onEditChangeFinished(latestEdit) }
                )
                CompactSlider(
                    "الحجم Y",
                    edit.scaleY,
                    0.25f..3f,
                    String.format(Locale.US, "%.2f×", edit.scaleY),
                    { onEditChange(edit.copy(scaleY = it)) },
                    { onEditChangeFinished(latestEdit) }
                )
                CompactSlider(
                    "الحجم Z",
                    edit.scaleZ,
                    0.25f..3f,
                    String.format(Locale.US, "%.2f×", edit.scaleZ),
                    { onEditChange(edit.copy(scaleZ = it)) },
                    { onEditChangeFinished(latestEdit) }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.End)
                ) {
                    Text(
                        "تراجع",
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canUndo, onClick = onUndo)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        color = if (canUndo) StudioText else StudioMuted.copy(alpha = 0.45f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "إعادة",
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canRedo, onClick = onRedo)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        color = if (canRedo) StudioText else StudioMuted.copy(alpha = 0.45f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "إعادة ضبط التحويل",
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = {
                                onEditChange(TransformEdit())
                                onEditChangeFinished(TransformEdit())
                            })
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        color = StudioRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    "هذا العنصر لا يوفّر مكوّن Transform قابلاً للتحرير.",
                    color = StudioMuted,
                    fontSize = 10.sp
                )
            }

            Text(
                "إلغاء التحديد",
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClearSelection)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                color = StudioRed,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LightingPanel(
    preset: LightingPreset,
    onPresetChange: (LightingPreset) -> Unit,
    intensity: Float,
    onIntensityChange: (Float) -> Unit,
    rotation: Float,
    onRotationChange: (Float) -> Unit,
    rig: LightingRigSettings,
    onRigChange: (LightingRigSettings) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            LightingPreset.values().forEach { item ->
                NativeChoiceChip(item.title, item == preset) { onPresetChange(item) }
            }
        }
        CompactSlider(
            title = "شدة بيئة HDR",
            value = intensity,
            range = 2_000f..60_000f,
            valueLabel = String.format(Locale.US, "%.0f", intensity),
            onValueChange = onIntensityChange
        )
        CompactSlider(
            title = "دوران البيئة",
            value = rotation,
            range = 0f..360f,
            valueLabel = String.format(Locale.US, "%.0f°", rotation),
            onValueChange = onRotationChange
        )
        CompactSlider(
            title = "الضوء الرئيسي",
            value = rig.keyIntensityScale,
            range = 0f..2f,
            valueLabel = String.format(Locale.US, "%.2f×", rig.keyIntensityScale),
            onValueChange = { onRigChange(rig.copy(keyIntensityScale = it)) }
        )
        CompactSlider(
            title = "ضوء التعبئة",
            value = rig.fillIntensityScale,
            range = 0f..2f,
            valueLabel = String.format(Locale.US, "%.2f×", rig.fillIntensityScale),
            onValueChange = { onRigChange(rig.copy(fillIntensityScale = it)) }
        )
        CompactSlider(
            title = "ضوء الحافة",
            value = rig.rimIntensityScale,
            range = 0f..2f,
            valueLabel = String.format(Locale.US, "%.2f×", rig.rimIntensityScale),
            onValueChange = { onRigChange(rig.copy(rimIntensityScale = it)) }
        )
    }
}

@Composable
private fun ColorPanel(
    settings: GradeSettings,
    selectedPreset: ColorGradePreset?,
    onSettingsChange: (GradeSettings) -> Unit,
    onPresetSelected: (ColorGradePreset) -> Unit,
    onGradeChangeFinished: () -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ColorGradePreset.values().forEach { preset ->
                NativeChoiceChip(preset.title, selectedPreset == preset) {
                    onPresetSelected(preset)
                }
            }
        }
        CompactSlider(
            "التعريض",
            settings.exposure,
            -2f..2f,
            String.format(Locale.US, "%.2f EV", settings.exposure),
            { onSettingsChange(settings.copy(exposure = it)) },
            onGradeChangeFinished
        )
        CompactSlider(
            "السطوع",
            settings.brightness,
            -0.15f..0.15f,
            String.format(Locale.US, "%+.2f", settings.brightness),
            { onSettingsChange(settings.copy(brightness = it)) },
            onGradeChangeFinished
        )
        CompactSlider(
            "التباين",
            settings.contrast,
            0.5f..1.5f,
            String.format(Locale.US, "%.2f", settings.contrast),
            { onSettingsChange(settings.copy(contrast = it)) },
            onGradeChangeFinished
        )
        CompactSlider(
            "التشبع",
            settings.saturation,
            0f..2f,
            String.format(Locale.US, "%.2f", settings.saturation),
            { onSettingsChange(settings.copy(saturation = it)) },
            onGradeChangeFinished
        )
        CompactSlider(
            "تدوير اللون",
            settings.hueRotationDegrees,
            -180f..180f,
            String.format(Locale.US, "%.0f°", settings.hueRotationDegrees),
            { onSettingsChange(settings.copy(hueRotationDegrees = it)) },
            onGradeChangeFinished
        )
        CompactSlider(
            "Sepia",
            settings.sepia,
            0f..1f,
            String.format(Locale.US, "%.2f", settings.sepia),
            { onSettingsChange(settings.copy(sepia = it)) },
            onGradeChangeFinished
        )
        CompactSlider(
            "حرارة اللون",
            settings.temperature,
            -1f..1f,
            String.format(Locale.US, "%.2f", settings.temperature),
            { onSettingsChange(settings.copy(temperature = it)) },
            onGradeChangeFinished
        )
        CompactSlider(
            "الصبغة",
            settings.tint,
            -1f..1f,
            String.format(Locale.US, "%.2f", settings.tint),
            { onSettingsChange(settings.copy(tint = it)) },
            onGradeChangeFinished
        )
        Text(
            "إعادة ضبط اللون",
            modifier = Modifier
                .align(Alignment.End)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onReset)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            color = StudioRed,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PerformancePanel(
    backend: RendererBackend,
    onBackendChange: (RendererBackend) -> Unit,
    capabilities: RendererCapabilities,
    metrics: FrameMetrics
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            NativeChoiceChip("OpenGL ES", backend == RendererBackend.OPENGL) { onBackendChange(RendererBackend.OPENGL) }
            NativeChoiceChip(
                "Vulkan",
                backend == RendererBackend.VULKAN,
                enabled = capabilities.vulkan11Available
            ) { onBackendChange(RendererBackend.VULKAN) }
            Spacer(Modifier.weight(1f))
            Text("Vulkan " + capabilities.vulkanVersionLabel, color = StudioMuted, fontSize = 9.sp)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            MetricTile("FPS", if (metrics.fps > 0f) String.format(Locale.US, "%.1f", metrics.fps) else "—", Modifier.weight(1f))
            MetricTile("P95", if (metrics.p95FrameMs > 0f) String.format(Locale.US, "%.1f ms", metrics.p95FrameMs) else "—", Modifier.weight(1f))
            MetricTile("أول إطار", if (metrics.firstFrameMs > 0f) String.format(Locale.US, "%.0f ms", metrics.firstFrameMs) else "—", Modifier.weight(1f))
        }
        Text(
            "زمن الإطارات مأخوذ من Choreographer على CPU، وليس قياساً مباشراً لأداء GPU.",
            color = StudioMuted,
            fontSize = 9.sp
        )
    }
}

@Composable
private fun NativeChoiceChip(
    title: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick),
        color = if (selected) StudioRed else StudioSurfaceRaised,
        contentColor = if (selected) Color.White else if (enabled) StudioText else StudioMuted,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, if (selected) StudioRed else StudioStroke)
    ) {
        Text(
            title,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CompactSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {}
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = StudioMuted, fontSize = 10.sp)
            Text(valueLabel, color = StudioText, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            onValueChangeFinished = onValueChangeFinished,
            modifier = Modifier.height(30.dp)
        )
    }
}

@Composable
private fun MetricTile(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = StudioSurfaceRaised, shape = RoundedCornerShape(9.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = StudioMuted, fontSize = 9.sp)
            Text(value, color = StudioText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
    STUDIO("استوديو"),
    SUNSET("غروب"),
    SHOWROOM("معرض"),
    DRAMATIC("درامي")
}

data class FrameMetrics(
    val fps: Float,
    val p95FrameMs: Float,
    val firstFrameMs: Float
) {
    companion object {
        val EMPTY = FrameMetrics(0f, 0f, 0f)
    }
}
