package com.studio3dpro.nativepoc

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.SurfaceView
import android.widget.FrameLayout
import com.google.android.filament.ColorGrading
import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Skybox
import com.google.android.filament.Texture
import com.google.android.filament.ToneMapper
import com.google.android.filament.View
import com.google.android.filament.utils.HDRLoader
import com.google.android.filament.utils.IBLPrefilterContext
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import com.google.android.filament.EntityManager
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class FilamentSurfaceView(
    context: Context,
    private val backend: RendererBackend,
    initialLightingPreset: LightingPreset,
    initialEnvironmentIntensity: Float,
    initialEnvironmentRotation: Float,
    initialGrade: GradeSettings,
    initialGradeRevision: Int,
    private val onMetrics: (FrameMetrics) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onSelection: (String?, Boolean) -> Unit
) : FrameLayout(context) {

    private val tapGestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(event: MotionEvent): Boolean {
                pickAt(event.x, event.y)
                return true
            }
        }
    )

    private var surfaceView: SurfaceView = createSurfaceView()

    private var engine: Engine? = null
    private var viewer: ModelViewer? = null
    private var indirectLight: IndirectLight? = null
    private var skybox: Skybox? = null
    private var colorGrading: ColorGrading? = null
    private var environmentCube: Texture? = null
    private var reflectionCube: Texture? = null
    private var environmentIntensity = initialEnvironmentIntensity
    private var environmentRotation = initialEnvironmentRotation
    private var lightingRig = LightingRigSettings()
    private var appliedGradeRevision = Int.MIN_VALUE
    private var latestGrade = initialGrade
    private var latestGradeRevision = initialGradeRevision
    private var selectedEngineEntity = 0
    private var selectedBaseTransform: FloatArray? = null
    private var appliedTransformEdit = TransformEdit()
    private var running = false
    private var disposed = false

    /**
     * Filament 1.82.0's ModelViewer destroys its engine from a SurfaceView detach
     * listener. Each ModelViewer instance must therefore keep a one-shot SurfaceView:
     * after detach we replace that SurfaceView instead of reusing it.
     */
    private val surfaceAttachStateListener: android.view.View.OnAttachStateChangeListener =
        object : android.view.View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: android.view.View) = Unit

        override fun onViewDetachedFromWindow(view: android.view.View) {
            if (view !== surfaceView) return
            pauseRendering()
            forgetRendererDestroyedByModelViewer()

            if (!disposed) {
                post {
                    if (disposed || surfaceView !== view) return@post
                    removeView(view)
                    val replacement = createSurfaceView()
                    surfaceView = replacement
                    replacement.addOnAttachStateChangeListener(surfaceAttachStateListener)
                    initialiseRenderer(appliedPreset, latestGrade, latestGradeRevision)
                    addView(replacement, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
                    if (isAttachedToWindow) resumeRendering()
                }
            }
        }
    }
    private var firstFrameNanos = 0L
    private var startNanos = System.nanoTime()
    private var lastMetricsEmission = 0L
    private var lastFrameNanos = 0L
    private var lastModelProgressBucket = -1
    private var modelLoadCompleted = false
    private val frameIntervals = ArrayDeque<Float>()
    private val customLightEntities = mutableListOf<Int>()
    private var appliedPreset = initialLightingPreset

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running || disposed) return
            Choreographer.getInstance().postFrameCallback(this)
            val didRender = try {
                viewer?.render(frameTimeNanos) == true
            } catch (error: Throwable) {
                Log.e(TAG, "Filament render loop failed", error)
                onStatus("توقف العرض: ${error.message ?: error.javaClass.simpleName}")
                false
            }
            if (didRender) {
                if (firstFrameNanos == 0L) {
                    firstFrameNanos = frameTimeNanos
                    onStatus("تم رسم أول إطار — ${backend.label}")
                }
                if (lastFrameNanos != 0L) {
                    val deltaMs = (frameTimeNanos - lastFrameNanos) / 1_000_000f
                    if (deltaMs in 1f..500f) {
                        if (frameIntervals.size >= 120) frameIntervals.removeFirst()
                        frameIntervals.addLast(deltaMs)
                    }
                }
                lastFrameNanos = frameTimeNanos
            }
            reportModelLoadProgress()
            if (lastMetricsEmission == 0L || frameTimeNanos - lastMetricsEmission >= 1_000_000_000L) {
                lastMetricsEmission = frameTimeNanos
                emitMetrics(frameTimeNanos)
            }
        }
    }

    init {
        surfaceView.addOnAttachStateChangeListener(surfaceAttachStateListener)
        addView(
            surfaceView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
        initialiseRenderer(initialLightingPreset, initialGrade, initialGradeRevision)
    }

    private fun pickAt(touchX: Float, touchY: Float) {
        val currentViewer = viewer ?: return
        if (disposed || surfaceView.width <= 0 || surfaceView.height <= 0) return

        val viewport = currentViewer.view.viewport
        val pixel = ViewportCoordinates.mapTap(
            touchX = touchX,
            touchY = touchY,
            surfaceWidth = surfaceView.width,
            surfaceHeight = surfaceView.height,
            viewportLeft = viewport.left,
            viewportBottom = viewport.bottom,
            viewportWidth = viewport.width,
            viewportHeight = viewport.height
        ) ?: return

        currentViewer.view.pick(
            pixel.x,
            pixel.y,
            Handler(Looper.getMainLooper()),
            View.OnPickCallback { result ->
                if (disposed || viewer !== currentViewer) return@OnPickCallback
                val entity = result.renderable
                if (entity == 0) {
                    clearSelection()
                    return@OnPickCallback
                }
                selectEntity(entity, currentViewer)
            }
        )
    }

    private fun selectEntity(entity: Int, currentViewer: ModelViewer) {
        selectedEngineEntity = entity
        selectedBaseTransform = null
        appliedTransformEdit = TransformEdit()

        val transformManager = engine?.transformManager
        if (transformManager != null && transformManager.hasComponent(entity)) {
            val instance = transformManager.getInstance(entity)
            if (instance != 0) {
                val baseTransform = transformManager.getTransform(instance, null)
                if (TransformMath.canEdit(baseTransform)) {
                    selectedBaseTransform = baseTransform
                }
            }
        }

        val name = currentViewer.asset?.getName(entity)
            ?.takeIf { it.isNotBlank() }
            ?: "عنصر ثلاثي الأبعاد"
        onSelection(name, selectedBaseTransform != null)
    }

    fun clearSelection() {
        selectedEngineEntity = 0
        selectedBaseTransform = null
        appliedTransformEdit = TransformEdit()
        onSelection(null, false)
    }

    fun updateSelectedTransform(edit: TransformEdit) {
        if (disposed || selectedEngineEntity == 0 || edit == appliedTransformEdit) return
        val baseTransform = selectedBaseTransform ?: return
        val transformManager = engine?.transformManager ?: return
        if (!transformManager.hasComponent(selectedEngineEntity)) {
            clearSelection()
            return
        }

        // TransformManager instances are transient; resolve the current instance for each edit.
        val instance = transformManager.getInstance(selectedEngineEntity)
        if (instance == 0) {
            clearSelection()
            return
        }

        val updated = TransformMath.apply(baseTransform, edit) ?: return
        transformManager.setTransform(instance, updated)
        appliedTransformEdit = edit
    }

    private fun createSurfaceView(): SurfaceView = SurfaceView(context).apply {
        setZOrderMediaOverlay(true)
        holder.setFormat(PixelFormat.OPAQUE)
        setOnTouchListener { _, event: MotionEvent ->
            viewer?.onTouchEvent(event)
            tapGestureDetector.onTouchEvent(event)
            true
        }
    }

    private fun initialiseRenderer(
        preset: LightingPreset,
        grade: GradeSettings,
        gradeRevision: Int
    ) {
        clearSelection()
        startNanos = System.nanoTime()
        firstFrameNanos = 0L
        lastFrameNanos = 0L
        lastMetricsEmission = 0L
        frameIntervals.clear()
        try {
            Utils.init()
            val selectedBackend = when (backend) {
                RendererBackend.OPENGL -> Engine.Backend.OPENGL
                RendererBackend.VULKAN -> Engine.Backend.VULKAN
            }
            val createdEngine = Engine.create(selectedBackend)
            engine = createdEngine
            val modelViewer = ModelViewer(surfaceView, engine = createdEngine)
            viewer = modelViewer

            configureView(modelViewer.view)
            loadCalibrationModel(modelViewer)
            createHdrEnvironment(createdEngine, modelViewer)
            createAuxiliaryLights(createdEngine, modelViewer)
            updateLighting(preset, environmentIntensity, environmentRotation, lightingRig)
            updateColorGrade(grade, gradeRevision)
            onStatus("تم إنشاء ${backend.label} — تحميل المشهد المرجعي")
        } catch (error: Throwable) {
            Log.e(TAG, "Renderer initialisation failed for ${backend.label}", error)
            onStatus("تعذر إنشاء ${backend.label}: ${error.message ?: error.javaClass.simpleName}")
        }
    }

    private fun configureView(view: View) {
        view.renderQuality = view.renderQuality.apply {
            hdrColorBuffer = View.QualityLevel.MEDIUM
        }
        view.multiSampleAntiAliasingOptions = view.multiSampleAntiAliasingOptions.apply {
            enabled = true
        }
        view.antiAliasing = View.AntiAliasing.FXAA
        view.ambientOcclusionOptions = view.ambientOcclusionOptions.apply {
            enabled = true
        }
        view.bloomOptions = view.bloomOptions.apply {
            enabled = true
        }
        view.isPostProcessingEnabled = true
    }

    private fun loadCalibrationModel(modelViewer: ModelViewer) {
        val bytes = context.assets.open("reference_sphere.glb").use { it.readBytes() }
        check(bytes.isNotEmpty()) { "reference_sphere.glb is empty" }

        modelViewer.loadModelGlb(ByteBuffer.wrap(bytes))
        val asset = modelViewer.asset
            ?: throw IllegalStateException("Filament could not create the reference GLB asset")
        check(asset.renderableEntities.isNotEmpty()) {
            "reference_sphere.glb contains no renderable entities"
        }

        val halfExtent = asset.boundingBox.halfExtent
        check(halfExtent.size >= 3 && halfExtent.take(3).all { it.isFinite() }) {
            "reference_sphere.glb has invalid bounds"
        }
        val maxHalfExtent = maxOf(
            kotlin.math.abs(halfExtent[0]),
            kotlin.math.abs(halfExtent[1]),
            kotlin.math.abs(halfExtent[2])
        )
        check(maxHalfExtent > 1e-6f) {
            "reference_sphere.glb has zero-sized bounds"
        }

        modelViewer.transformToUnitCube()
        lastModelProgressBucket = -1
        modelLoadCompleted = false
        onStatus("تم إنشاء النموذج المرجعي — بدء تحميل الخامات")
    }

    private fun reportModelLoadProgress() {
        val modelViewer = viewer ?: return
        if (modelViewer.asset == null || modelLoadCompleted) return

        val percentage = ModelLoadProgress.percent(modelViewer.progress) ?: return
        if (percentage >= 100) {
            modelLoadCompleted = true
            lastModelProgressBucket = 10
            onStatus("اكتمل تحميل النموذج المرجعي وخاماته")
            return
        }

        val bucket = percentage / 10
        if (bucket != lastModelProgressBucket) {
            lastModelProgressBucket = bucket
            onStatus("تحميل النموذج المرجعي: $percentage%")
        }
    }

    private fun createHdrEnvironment(engine: Engine, modelViewer: ModelViewer) {
        val hdrBytes = context.assets.open("studio_environment.hdr").use { it.readBytes() }
        val equirectangular = HDRLoader.createTexture(engine, ByteBuffer.wrap(hdrBytes))
            ?: throw IllegalStateException("HDRLoader could not decode studio_environment.hdr")

        var prefilterContext: IBLPrefilterContext? = null
        var equirectangularConverter: IBLPrefilterContext.EquirectangularToCubemap? = null
        var specularFilter: IBLPrefilterContext.SpecularFilter? = null
        var cubemap: Texture? = null
        var reflections: Texture? = null
        var newIndirectLight: IndirectLight? = null
        var newSkybox: Skybox? = null
        var equirectangularReleased = false
        var ownershipTransferred = false

        try {
            prefilterContext = IBLPrefilterContext(engine)
            equirectangularConverter =
                IBLPrefilterContext.EquirectangularToCubemap(prefilterContext)
            cubemap = equirectangularConverter.run(equirectangular)
            // Texture.wrap(0) creates an unusable wrapper; validate native handles immediately.
            cubemap.getNativeObject()

            // The converter no longer needs the source after producing the cubemap.
            engine.destroyTexture(equirectangular)
            equirectangularReleased = true
            equirectangularConverter.destroy()
            equirectangularConverter = null

            specularFilter = IBLPrefilterContext.SpecularFilter(prefilterContext)
            reflections = specularFilter.run(cubemap)
            reflections.getNativeObject()
            specularFilter.destroy()
            specularFilter = null

            prefilterContext.destroy()
            prefilterContext = null

            newIndirectLight = IndirectLight.Builder()
                .reflections(reflections)
                .intensity(environmentIntensity)
                .build(engine)
            newSkybox = Skybox.Builder()
                .environment(cubemap)
                .build(engine)

            // Attach scene resources only after all GPU objects have been constructed.
            modelViewer.scene.indirectLight = newIndirectLight
            modelViewer.scene.skybox = newSkybox

            // ModelViewer owns and releases these two textures from destroy().
            modelViewer.indirectLightCubemap = reflections
            modelViewer.skyboxCubemap = cubemap

            indirectLight = newIndirectLight
            skybox = newSkybox
            environmentCube = cubemap
            reflectionCube = reflections
            ownershipTransferred = true
        } finally {
            // Helper objects and temporary HDR textures are always released, including on
            // exceptions in either prefilter pass or either lighting-object builder.
            equirectangularConverter?.let { helper ->
                runCatching { helper.destroy() }
                    .onFailure { Log.w(TAG, "Equirectangular converter cleanup failed", it) }
            }
            specularFilter?.let { helper ->
                runCatching { helper.destroy() }
                    .onFailure { Log.w(TAG, "Specular filter cleanup failed", it) }
            }
            prefilterContext?.let { helperContext ->
                runCatching { helperContext.destroy() }
                    .onFailure { Log.w(TAG, "IBL prefilter context cleanup failed", it) }
            }
            if (!equirectangularReleased) {
                runCatching { engine.destroyTexture(equirectangular) }
                    .onFailure { Log.w(TAG, "Source HDR texture cleanup failed", it) }
            }

            if (!ownershipTransferred) {
                // Undo any partial scene/view assignment before releasing the GPU resources.
                if (modelViewer.scene.indirectLight === newIndirectLight) {
                    modelViewer.scene.indirectLight = null
                }
                if (modelViewer.scene.skybox === newSkybox) {
                    modelViewer.scene.skybox = null
                }
                if (modelViewer.indirectLightCubemap === reflections) {
                    modelViewer.indirectLightCubemap = null
                }
                if (modelViewer.skyboxCubemap === cubemap) {
                    modelViewer.skyboxCubemap = null
                }

                newIndirectLight?.let { resource ->
                    runCatching { engine.destroyIndirectLight(resource) }
                        .onFailure { Log.w(TAG, "IndirectLight rollback failed", it) }
                }
                newSkybox?.let { resource ->
                    runCatching { engine.destroySkybox(resource) }
                        .onFailure { Log.w(TAG, "Skybox rollback failed", it) }
                }
                reflections?.let { texture ->
                    runCatching { engine.destroyTexture(texture) }
                        .onFailure { Log.w(TAG, "Reflection cubemap rollback failed", it) }
                }
                cubemap?.let { texture ->
                    runCatching { engine.destroyTexture(texture) }
                        .onFailure { Log.w(TAG, "Environment cubemap rollback failed", it) }
                }
            }
        }
    }

    private fun createAuxiliaryLights(engine: Engine, modelViewer: ModelViewer) {
        val manager = engine.lightManager
        val fill = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.62f, 0.68f, 0.78f)
            .intensity(18_000f)
            .direction(-0.7f, -0.5f, 0.4f)
            .castShadows(false)
            .build(engine, fill)
        modelViewer.scene.addEntity(fill)
        customLightEntities += fill

        val rim = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.42f, 0.58f, 1.0f)
            .intensity(12_000f)
            .direction(0.8f, -0.2f, -0.6f)
            .castShadows(false)
            .build(engine, rim)
        modelViewer.scene.addEntity(rim)
        customLightEntities += rim

        // Force resolution of the primary light instance now, so later updates use a valid handle.
        manager.getInstance(modelViewer.light)
    }

    fun updateLighting(
        preset: LightingPreset,
        environmentIntensity: Float,
        environmentRotationDegrees: Float,
        rig: LightingRigSettings
    ) {
        if (disposed) return
        this.environmentIntensity = environmentIntensity.coerceIn(2_000f, 60_000f)
        this.environmentRotation = environmentRotationDegrees.coerceIn(0f, 360f)
        this.lightingRig = LightingMath.normalized(rig)
        appliedPreset = preset

        val currentEngine = engine ?: return
        val modelViewer = viewer ?: return
        val lightManager = currentEngine.lightManager

        val key = when (preset) {
            LightingPreset.STUDIO -> LightValues(
                color = rgbHex(0xFFFFFF), intensity = 100_000f, direction = floatArrayOf(-0.48f, -0.72f, -0.50f)
            )
            LightingPreset.SUNSET -> LightValues(
                color = rgbHex(0xFFB482), intensity = 120_000f, direction = floatArrayOf(-0.80f, -0.26f, -0.54f)
            )
            LightingPreset.SHOWROOM -> LightValues(
                color = rgbHex(0xF8FAFC), intensity = 110_000f, direction = floatArrayOf(-0.24f, -0.90f, -0.36f)
            )
            LightingPreset.DRAMATIC -> LightValues(
                color = rgbHex(0xFFF7ED), intensity = 135_000f, direction = floatArrayOf(0.70f, -0.62f, -0.35f)
            )
        }

        val keyInstance = lightManager.getInstance(modelViewer.light)
        if (keyInstance != 0) {
            lightManager.setColor(keyInstance, key.color)
            lightManager.setIntensity(
                keyInstance,
                LightingMath.scaledIntensity(key.intensity, lightingRig.keyIntensityScale)
            )
            lightManager.setDirection(keyInstance, key.direction)
        }

        val fillInstance = customLightEntities.getOrNull(0)?.let(lightManager::getInstance) ?: 0
        if (fillInstance != 0) {
            val fillColor = if (preset == LightingPreset.SUNSET) rgbHex(0xFDA4AF) else rgbHex(0xF8FAFC)
            lightManager.setColor(fillInstance, fillColor)
            val fillBaseIntensity = if (preset == LightingPreset.DRAMATIC) 8_000f else 18_000f
            lightManager.setIntensity(
                fillInstance,
                LightingMath.scaledIntensity(fillBaseIntensity, lightingRig.fillIntensityScale)
            )
        }

        val rimInstance = customLightEntities.getOrNull(1)?.let(lightManager::getInstance) ?: 0
        if (rimInstance != 0) {
            val rimColor = when (preset) {
                LightingPreset.SUNSET -> rgbHex(0xA78BFA)
                LightingPreset.DRAMATIC -> rgbHex(0xF43F5E)
                LightingPreset.SHOWROOM -> rgbHex(0xE2E8F0)
                LightingPreset.STUDIO -> rgbHex(0x93C5FD)
            }
            lightManager.setColor(rimInstance, rimColor)
            val rimBaseIntensity = when (preset) {
                LightingPreset.DRAMATIC -> 24_000f
                LightingPreset.SHOWROOM -> 18_000f
                else -> 15_000f
            }
            lightManager.setIntensity(
                rimInstance,
                LightingMath.scaledIntensity(rimBaseIntensity, lightingRig.rimIntensityScale)
            )
        }

        indirectLight?.let { light ->
            light.intensity = this.environmentIntensity
            light.setRotation(rotationY(this.environmentRotation))
        }
    }

    fun updateColorGrade(settings: GradeSettings, revision: Int) {
        if (disposed) return
        latestGrade = settings
        latestGradeRevision = revision
        if (revision == appliedGradeRevision) return
        val currentEngine = engine ?: return
        val currentViewer = viewer ?: return

        try {
            // ToneMapper is consumed synchronously while the LUT is built.
            val acesToneMapper = ToneMapper.ACES()
            val channelMixer = ColorGradeMath.channelMixer(
                hueRotationDegrees = settings.hueRotationDegrees,
                sepia = settings.sepia
            )
            val brightnessOffset = ColorGradeMath.brightnessOffset(settings.brightness)
            val next = ColorGrading.Builder()
                .quality(ColorGrading.QualityLevel.HIGH)
                .toneMapper(acesToneMapper)
                .exposure(settings.exposure.coerceIn(-2f, 2f))
                .whiteBalance(
                    settings.temperature.coerceIn(-1f, 1f),
                    settings.tint.coerceIn(-1f, 1f)
                )
                .channelMixer(
                    channelMixer[0], channelMixer[1], channelMixer[2],
                    channelMixer[3], channelMixer[4], channelMixer[5],
                    channelMixer[6], channelMixer[7], channelMixer[8]
                )
                .slopeOffsetPower(
                    1f, 1f, 1f,
                    brightnessOffset, brightnessOffset, brightnessOffset,
                    1f, 1f, 1f
                )
                .contrast(settings.contrast.coerceIn(0.5f, 1.5f))
                .saturation(settings.saturation.coerceIn(0f, 2f))
                .gamutMapping(true)
                .luminanceScaling(true)
                .build(currentEngine)

            val previous = colorGrading
            currentViewer.view.colorGrading = next
            colorGrading = next
            if (previous != null) currentEngine.destroyColorGrading(previous)
            appliedGradeRevision = revision
            onStatus("تدرج اللون فعال — ACES / HDR")
        } catch (error: Throwable) {
            Log.e(TAG, "Color grading update failed", error)
            onStatus("تعذر تحديث اللون: ${error.message ?: error.javaClass.simpleName}")
        }
    }

    private fun emitMetrics(frameTimeNanos: Long) {
        val values = frameIntervals.toList()
        if (values.isEmpty()) {
            onMetrics(FrameMetrics.EMPTY)
            return
        }
        val sorted = values.sorted()
        val mean = values.average().toFloat()
        val p95Index = ((sorted.size - 1) * 0.95f).toInt().coerceIn(0, sorted.lastIndex)
        val firstFrameMs = if (firstFrameNanos == 0L) 0f else (firstFrameNanos - startNanos) / 1_000_000f
        onMetrics(
            FrameMetrics(
                fps = if (mean > 0f) 1_000f / mean else 0f,
                p95FrameMs = sorted[p95Index],
                firstFrameMs = firstFrameMs
            )
        )
    }

    private fun rgbHex(hex: Int): FloatArray {
        fun linear(channel: Int): Float {
            val value = channel / 255f
            return if (value <= 0.04045f) value / 12.92f else Math.pow(((value + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        }
        return floatArrayOf(
            linear((hex shr 16) and 0xff),
            linear((hex shr 8) and 0xff),
            linear(hex and 0xff)
        )
    }

    private fun rotationY(degrees: Float): FloatArray {
        val radians = degrees * (PI.toFloat() / 180f)
        val c = cos(radians)
        val s = sin(radians)
        return floatArrayOf(c, 0f, -s, 0f, 1f, 0f, s, 0f, c)
    }

    fun resumeRendering() {
        if (disposed || running) return
        running = true
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun pauseRendering() {
        if (!running) return
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        try {
            engine?.flushAndWait()
        } catch (error: Throwable) {
            Log.w(TAG, "Flush on pause failed", error)
        }
    }

    fun dispose() {
        if (disposed) return
        disposed = true
        pauseRendering()
        surfaceView.setOnTouchListener(null)

        if (surfaceView.isAttachedToWindow) {
            // ModelViewer 1.82.0 owns a detach listener that destroys its engine.
            // Detach the SurfaceView and let that listener perform the one-time destroy.
            removeView(surfaceView)
        } else {
            // A viewer created for a view that was never attached has no detach callback.
            destroyRendererExplicitly()
        }
    }

    private fun destroyRendererExplicitly() {
        val currentEngine = engine
        val currentViewer = viewer
        if (currentViewer != null) {
            if (currentEngine != null) {
                runCatching { currentViewer.view.colorGrading = null }
                runCatching { currentViewer.scene.indirectLight = null }
                runCatching { currentViewer.scene.skybox = null }

                colorGrading?.let { resource ->
                    runCatching { currentEngine.destroyColorGrading(resource) }
                }
                indirectLight?.let { resource ->
                    runCatching { currentEngine.destroyIndirectLight(resource) }
                }
                skybox?.let { resource ->
                    runCatching { currentEngine.destroySkybox(resource) }
                }

                customLightEntities.forEach { entity ->
                    runCatching { currentViewer.scene.remove(entity) }
                    runCatching { currentEngine.destroyEntity(entity) }
                    runCatching { EntityManager.get().destroy(entity) }
                }
            }
            runCatching { currentViewer.destroy() }
                .onFailure { Log.e(TAG, "Renderer cleanup failed", it) }
        } else {
            runCatching { currentEngine?.destroy() }
                .onFailure { Log.e(TAG, "Engine cleanup failed", it) }
        }
        clearRendererReferences()
    }

    /**
     * ModelViewer 1.82.0 owns Engine destruction in its SurfaceView detach listener.
     * This callback may run before or after that listener, so it only relinquishes
     * app-owned handles and never calls destroy() on the viewer or engine.
     */
    private fun forgetRendererDestroyedByModelViewer() {
        customLightEntities.forEach { entity ->
            runCatching { EntityManager.get().destroy(entity) }
                .onFailure { Log.w(TAG, "Entity handle cleanup failed", it) }
        }
        clearRendererReferences()
    }

    private fun clearRendererReferences() {
        viewer = null
        engine = null
        indirectLight = null
        skybox = null
        colorGrading = null
        environmentCube = null
        reflectionCube = null
        customLightEntities.clear()
        appliedGradeRevision = Int.MIN_VALUE
        firstFrameNanos = 0L
        lastFrameNanos = 0L
        lastMetricsEmission = 0L
        frameIntervals.clear()
        selectedEngineEntity = 0
        selectedBaseTransform = null
        appliedTransformEdit = TransformEdit()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (viewer != null) resumeRendering()
    }

    override fun onDetachedFromWindow() {
        pauseRendering()
        super.onDetachedFromWindow()
    }

    private data class LightValues(
        val color: FloatArray,
        val intensity: Float,
        val direction: FloatArray
    )

    companion object {
        private const val TAG = "Studio3DRenderer"
    }
}
