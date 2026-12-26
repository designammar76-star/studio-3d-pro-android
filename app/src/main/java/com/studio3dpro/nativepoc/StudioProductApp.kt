package com.studio3dpro.nativepoc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private object StudioPalette {
    val bg = Color(0xFF0B0F14)
    val surface = Color(0xFF151B23)
    val raised = Color(0xFF1D2631)
    val line = Color(0xFF2F3E4C)
    val red = Color(0xFFE53935)
    val text = Color(0xFFF4F6F8)
    val muted = Color(0xFF9AA6B2)
    val blue = Color(0xFF3882F6)
    val green = Color(0xFF22C55E)
    val amber = Color(0xFFF59E0B)
}

private enum class ProductPage(val title: String, val glyph: String) {
    PROJECTS("المشاريع", "▦"), EDITOR("المحرر", "◇"), ASSETS("المجسمات", "⬡"),
    MATERIALS("الخامات", "◈"), LIGHTING("الإضاءة", "☼"), CITY("تخطيط المدن", "⌘"),
    INSPECTOR("خصائص العنصر", "☷"), EXPORT("التصدير", "⇧"), SETTINGS("الإعدادات", "⚙")
}

class StudioProductActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { StudioTheme { StudioProductRoot() } }
    }
}

@Composable
private fun StudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = StudioPalette.red, onPrimary = Color.White,
            secondary = StudioPalette.blue, background = StudioPalette.bg,
            surface = StudioPalette.surface, surfaceVariant = StudioPalette.raised,
            onSurface = StudioPalette.text, onSurfaceVariant = StudioPalette.muted
        ), content = content
    )
}

@Composable
private fun StudioProductRoot() {
    var page by remember { mutableStateOf(ProductPage.PROJECTS) }
    var showCreate by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var recentProject by remember { mutableStateOf("مشروع تجريبي") }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = StudioPalette.bg,
            topBar = { StudioTopBar(page) { page = ProductPage.SETTINGS } },
            bottomBar = {
                NavigationBar(containerColor = StudioPalette.surface, tonalElevation = 0.dp) {
                    listOf(ProductPage.PROJECTS, ProductPage.EDITOR, ProductPage.ASSETS, ProductPage.SETTINGS).forEach {
                        NavigationBarItem(
                            selected = page == it, onClick = { page = it },
                            icon = { Text(it.glyph, fontSize = 20.sp) },
                            label = { Text(it.title, fontSize = 10.sp, maxLines = 1) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    ProductPage.PROJECTS -> ProjectsScreen(recentProject, { showCreate = true }, { page = ProductPage.EDITOR }, { page = it })
                    ProductPage.EDITOR -> EditorScreen { page = it }
                    ProductPage.ASSETS -> AssetsScreen { page = ProductPage.EDITOR }
                    ProductPage.MATERIALS -> MaterialsScreen()
                    ProductPage.LIGHTING -> LightingScreen()
                    ProductPage.CITY -> CityScreen()
                    ProductPage.INSPECTOR -> InspectorScreen()
                    ProductPage.EXPORT -> ExportScreen()
                    ProductPage.SETTINGS -> SettingsScreen()
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false }, containerColor = StudioPalette.surface,
            title = { Text("مشروع جديد", color = StudioPalette.text) },
            text = { OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("اسم المشروع") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    recentProject = projectName.trim().ifBlank { "مشروع بلا عنوان" }
                    projectName = ""; showCreate = false; page = ProductPage.EDITOR
                }) { Text("إنشاء", color = StudioPalette.red) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun StudioTopBar(page: ProductPage, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(StudioPalette.bg).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = StudioPalette.red, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(42.dp)) {
            Box(contentAlignment = Alignment.Center) { Text("3D", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp) }
        }
        Column(Modifier.weight(1f).padding(horizontal = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("STUDIO 3D PRO", color = StudioPalette.text, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            Text(page.title, color = StudioPalette.muted, fontSize = 11.sp)
        }
        Surface(Modifier.size(40.dp).clickable(onClick = onSettings), color = StudioPalette.surface, shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioPalette.line)) {
            Box(contentAlignment = Alignment.Center) { Text("⚙", color = StudioPalette.text, fontSize = 18.sp) }
        }
    }
}

@Composable
private fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
private fun PageTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = StudioPalette.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = StudioPalette.muted, fontSize = 11.sp)
    }
}

@Composable
private fun ProjectsScreen(
    recent: String, onNew: () -> Unit, onOpen: () -> Unit, onNavigate: (ProductPage) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item { PageTitle("مساحة الإبداع تبدأ هنا", "أنشئ مشاهدك ثلاثية الأبعاد ونظّم أصولك وابنِ عوالمك.") }
        item {
            Surface(color = StudioPalette.surface, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioPalette.line)) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ابدأ مشروعاً جديداً", color = StudioPalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("مساحة عمل فارغة جاهزة للتصميم", color = StudioPalette.muted, fontSize = 10.sp)
                        }
                        Surface(color = StudioPalette.red.copy(alpha = .14f), shape = RoundedCornerShape(12.dp), modifier = Modifier.size(46.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text("+", color = StudioPalette.red, fontSize = 28.sp) }
                        }
                    }
                    Button(onClick = onNew, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = StudioPalette.red)) {
                        Text("إنشاء مشروع جديد", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Text("المشاريع الأخيرة", color = StudioPalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        item { ProjectTile(recent, onOpen) }
        item { Text("أدوات الاستوديو", color = StudioPalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        items(listOf(
            Triple(ProductPage.ASSETS, "مكتبة المجسمات", "نماذج وأصول ثلاثية الأبعاد"),
            Triple(ProductPage.MATERIALS, "مكتبة الخامات", "خامات PBR وإعدادات السطح"),
            Triple(ProductPage.LIGHTING, "الإضاءة والبيئة", "مصادر الضوء وبيئات HDR"),
            Triple(ProductPage.CITY, "تخطيط المدن", "الطرق والعناصر العمرانية"),
            Triple(ProductPage.EXPORT, "التصدير والمشاركة", "GLB وOBJ وSTL وصيغ أخرى")
        )) { (target, title, subtitle) -> ToolRow(target.glyph, title, subtitle) { onNavigate(target) } }
    }
}

@Composable
private fun ProjectTile(title: String, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), color = StudioPalette.surface, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioPalette.line)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(82.dp, 70.dp).background(StudioPalette.raised, RoundedCornerShape(11.dp))) { SceneMark(Modifier.fillMaxSize()) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, color = StudioPalette.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("مشهد ثلاثي الأبعاد • مساحة محلية", color = StudioPalette.muted, fontSize = 10.sp)
                Text("محلي", color = StudioPalette.green, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
            Text("‹", color = StudioPalette.muted, fontSize = 24.sp)
        }
    }
}

@Composable
private fun SceneMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width * .5f, size.height * .52f)
        val s = size.minDimension * .24f
        val p = Path().apply {
            moveTo(c.x, c.y - s); lineTo(c.x + s, c.y - s * .45f); lineTo(c.x, c.y + s * .1f); lineTo(c.x - s, c.y - s * .45f); close()
            moveTo(c.x - s, c.y - s * .45f); lineTo(c.x - s, c.y + s * .55f); lineTo(c.x, c.y + s * 1.1f); lineTo(c.x, c.y + s * .1f)
            moveTo(c.x, c.y + s * .1f); lineTo(c.x + s, c.y + s * .55f); lineTo(c.x + s, c.y - s * .45f)
        }
        drawPath(p, StudioPalette.red, style = Stroke(width = 2.dp.toPx()))
        drawLine(StudioPalette.blue, Offset(c.x, c.y - s), Offset(c.x, c.y - s * 1.5f), 2.dp.toPx())
        drawLine(StudioPalette.green, c, Offset(c.x + s * 1.4f, c.y + s * .4f), 2.dp.toPx())
    }
}

@Composable
private fun ToolRow(glyph: String, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), color = StudioPalette.surface, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioPalette.line)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = StudioPalette.raised, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(glyph, color = StudioPalette.red, fontSize = 19.sp) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = StudioPalette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = StudioPalette.muted, fontSize = 10.sp)
            }
            Text("‹", color = StudioPalette.muted, fontSize = 22.sp)
        }
    }
}

@Composable
private fun EditorScreen(onOpen: (ProductPage) -> Unit) {
    PageColumn {
        PageTitle("محرر المشهد", "تحرير ثلاثي الأبعاد • مساحة عمل أصلية لنظام Android")
        Box(Modifier.weight(1f).fillMaxWidth().border(1.dp, StudioPalette.line, RoundedCornerShape(18.dp)).background(Color(0xFF070B10), RoundedCornerShape(18.dp))) {
            SceneMark(Modifier.fillMaxSize().padding(26.dp))
            Surface(Modifier.align(Alignment.TopStart).padding(11.dp), color = StudioPalette.surface, shape = RoundedCornerShape(8.dp)) {
                Text("معاينة واجهة • المحرك قيد التقييم", color = StudioPalette.muted, fontSize = 9.sp, modifier = Modifier.padding(8.dp))
            }
            Surface(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), color = StudioPalette.surface, shape = RoundedCornerShape(18.dp)) {
                Text("اسحب للتدوير  •  قرّب بإصبعين", color = StudioPalette.text, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(ProductPage.ASSETS, ProductPage.MATERIALS, ProductPage.LIGHTING, ProductPage.INSPECTOR, ProductPage.CITY, ProductPage.EXPORT).forEach {
                FilterChip(selected = false, onClick = { onOpen(it) }, label = { Text(it.title, fontSize = 10.sp) }, leadingIcon = { Text(it.glyph) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickAction("إضافة مجسم", "+") { onOpen(ProductPage.ASSETS) }
            QuickAction("الخامات", "◈") { onOpen(ProductPage.MATERIALS) }
            QuickAction("الإضاءة", "☼") { onOpen(ProductPage.LIGHTING) }
        }
    }
}

@Composable
private fun QuickAction(title: String, glyph: String, onClick: () -> Unit) {
    Surface(Modifier.width(100.dp).clickable(onClick = onClick), color = StudioPalette.surface, shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioPalette.line)) {
        Column(Modifier.padding(vertical = 11.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(glyph, color = StudioPalette.red, fontSize = 18.sp)
            Text(title, color = StudioPalette.text, fontSize = 10.sp)
        }
    }
}

@Composable
private fun AssetsScreen(onOpenEditor: () -> Unit) {
    PageColumn {
        PageTitle("مكتبة المجسمات", "اختر نموذجاً لإضافته إلى مساحة العمل.")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("الكل", "أشكال أساسية", "عناصر عمرانية", "طبيعة").forEach { AssistChip(onClick = {}, label = { Text(it, fontSize = 10.sp) }) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("مكعب", "كرة", "أسطوانة", "مخروط", "مبنى", "شجرة", "عمود إنارة", "طريق مستقيم")) {
                ToolRow("⬡", it, "أصل نموذجي • ربط المحرك قيد التنفيذ", onOpenEditor)
            }
        }
    }
}

@Composable
private fun MaterialsScreen() {
    PageColumn {
        PageTitle("مكتبة الخامات", "خامات PBR • ستُربط بنظام المواد بعد اعتماد المحرك.")
        val names = listOf("معدن مصقول", "ذهب", "ألمنيوم", "خرسانة", "خشب طبيعي", "زجاج")
        val swatches = listOf(StudioPalette.blue, StudioPalette.amber, Color.LightGray, Color.Gray, Color(0xFF8B5A35), Color(0xFF8CCEDB))
        names.chunked(2).forEachIndexed { row, values ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                values.forEachIndexed { col, name ->
                    val index = row * 2 + col
                    Column(Modifier.weight(1f)) {
                        Surface(Modifier.fillMaxWidth().aspectRatio(1.45f), color = swatches[index], shape = RoundedCornerShape(14.dp)) {}
                        Text(name, color = StudioPalette.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                        Text("PBR • معاينة", color = StudioPalette.muted, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LightingScreen() {
    var intensity by remember { mutableFloatStateOf(.65f) }
    var rotation by remember { mutableFloatStateOf(.35f) }
    var preset by remember { mutableStateOf("استوديو") }
    PageColumn {
        PageTitle("الإضاءة والبيئة", "تحكم بإعدادات الضوء وبيئة الانعكاس.")
        Surface(Modifier.fillMaxWidth().height(145.dp), color = StudioPalette.raised, shape = RoundedCornerShape(18.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text("HDR  /  IBL", color = StudioPalette.text, fontSize = 25.sp, fontWeight = FontWeight.Light)
                Text("معاينة إعدادات الإضاءة", color = StudioPalette.muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp))
            }
        }
        Text("أنماط الإضاءة", color = StudioPalette.text, fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("استوديو", "غروب", "معرض", "درامي").forEach { FilterChip(preset == it, { preset = it }, label = { Text(it, fontSize = 10.sp) }) }
        }
        ValueSlider("شدة البيئة", intensity) { intensity = it }
        ValueSlider("دوران البيئة", rotation) { rotation = it }
        Text("التحكم تجريبي وغير مربوط بعد بمحرك إنتاج معتمد.", color = StudioPalette.amber, fontSize = 10.sp)
    }
}

@Composable
private fun ValueSlider(title: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row { Text(title, color = StudioPalette.text, fontSize = 12.sp, modifier = Modifier.weight(1f)); Text("${(value * 100).toInt()}%", color = StudioPalette.muted, fontSize = 10.sp) }
        Slider(value = value, onValueChange = onChange)
    }
}

@Composable
private fun CityScreen() {
    PageColumn {
        PageTitle("تخطيط المدن والشوارع", "مكتبة القوالب العمرانية والهندسية.")
        listOf("طريق مستقيم", "تقاطع رباعي X", "تقاطع ثلاثي T", "تقاطع Y", "منحنى 45°", "عناصر الشارع").forEachIndexed { index, name ->
            ToolRow(listOf("━", "╋", "┳", "⋔", "⌒", "▤")[index], name, "قالب هندسي • بانتظار ربط المحرك") {}
        }
    }
}

@Composable
private fun InspectorScreen() {
    var visible by remember { mutableStateOf(true) }
    var x by remember { mutableFloatStateOf(.5f) }; var y by remember { mutableFloatStateOf(.5f) }; var z by remember { mutableFloatStateOf(.5f) }
    PageColumn {
        PageTitle("خصائص العنصر", "قيم التحويل والمظهر للعنصر المحدد.")
        Surface(color = StudioPalette.surface, shape = RoundedCornerShape(15.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioPalette.line)) {
            Column(Modifier.padding(14.dp)) {
                Text("العنصر المحدد", color = StudioPalette.muted, fontSize = 10.sp)
                Text("مجسم تجريبي", color = StudioPalette.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("مرئي", color = StudioPalette.text, modifier = Modifier.weight(1f))
                    Switch(visible, { visible = it })
                }
            }
        }
        Text("الموضع", color = StudioPalette.text, fontWeight = FontWeight.Bold)
        ValueSlider("X", x) { x = it }; ValueSlider("Y", y) { y = it }; ValueSlider("Z", z) { z = it }
        Text("الخصائص تجريبية وغير متصلة ببيانات مشهد محفوظة.", color = StudioPalette.amber, fontSize = 10.sp)
    }
}

@Composable
private fun ExportScreen() {
    PageColumn {
        PageTitle("التصدير والمشاركة", "اختر صيغة الإخراج المناسبة لمشروعك.")
        listOf("GLB / glTF", "OBJ", "STL", "FBX", "صورة PNG", "حزمة مشروع S3D").forEach {
            ToolRow("⇧", it, "سيتم تفعيل التصدير بعد تنفيذ خط الأنابيب والتحقق منه") {}
        }
        Text("لا توجد عملية تصدير مفعّلة في هذه المرحلة.", color = StudioPalette.amber, fontSize = 10.sp)
    }
}

@Composable
private fun SettingsScreen() {
    var haptics by remember { mutableStateOf(true) }; var autosave by remember { mutableStateOf(true) }
    PageColumn {
        PageTitle("الإعدادات", "تخصيص تجربة الاستوديو.")
        Preference("الاهتزاز اللمسي", "استجابة خفيفة للتفاعلات", haptics) { haptics = it }
        Preference("الحفظ التلقائي", "سيُفعّل مع نظام المشاريع", autosave) { autosave = it }
        ToolRow("ⓘ", "حول التطبيق", "Studio 3D Pro • Native Android") {}
        Text("الإعدادات محلية مؤقتاً في هذه النسخة.", color = StudioPalette.amber, fontSize = 10.sp)
    }
}

@Composable
private fun Preference(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(color = StudioPalette.surface, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, StudioPalette.line)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = StudioPalette.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = StudioPalette.muted, fontSize = 10.sp)
            }
            Switch(checked, onChange)
        }
    }
}
