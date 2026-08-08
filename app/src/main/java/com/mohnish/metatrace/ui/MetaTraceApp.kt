@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.mohnish.metatrace.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohnish.metatrace.MainViewModel
import com.mohnish.metatrace.ScanStatus
import com.mohnish.metatrace.data.GpsIntel
import com.mohnish.metatrace.data.MetadataTag
import com.mohnish.metatrace.data.PrivacyLevel
import com.mohnish.metatrace.data.ScanReport
import com.mohnish.metatrace.data.TagGroup
import kotlin.math.roundToInt

private enum class ConsoleScreen(val label: String, val glyph: String) {
    OVERVIEW("SCAN", "◉"),
    INTEL("INTEL", "⌁"),
    RAW("RAW", "≡")
}

@Composable
fun MetaTraceApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var screenOrdinal by rememberSaveable { mutableStateOf(0) }
    val screen = ConsoleScreen.entries[screenOrdinal.coerceIn(0, ConsoleScreen.entries.lastIndex)]

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            screenOrdinal = ConsoleScreen.OVERVIEW.ordinal
            vm.scan(uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Void, Color(0xFF071013), Void)
                )
            )
    ) {
        GridBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CyberHeader(
                scanning = state.status == ScanStatus.SCANNING,
                onNewScan = { launcher.launch(arrayOf("image/*", "application/octet-stream")) }
            )

            AnimatedContent(
                targetState = screen,
                label = "console-screen",
                modifier = Modifier.weight(1f)
            ) { target ->
                when (target) {
                    ConsoleScreen.OVERVIEW -> OverviewScreen(
                        status = state.status,
                        report = state.report,
                        preview = state.preview?.asImageBitmap(),
                        error = state.error,
                        onSelect = { launcher.launch(arrayOf("image/*", "application/octet-stream")) },
                        onClear = vm::clear,
                        onOpenIntel = { screenOrdinal = ConsoleScreen.INTEL.ordinal }
                    )
                    ConsoleScreen.INTEL -> IntelScreen(state.report)
                    ConsoleScreen.RAW -> RawScreen(state.report)
                }
            }

            if (state.report != null) {
                ConsoleBottomBar(
                    selected = screen,
                    onSelect = { screenOrdinal = it.ordinal }
                )
            }
        }
    }
}

@Composable
private fun GridBackdrop() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 28.dp.toPx()
        val gridColor = Acid.copy(alpha = 0.035f)
        var x = 0f
        while (x < size.width) {
            drawLine(gridColor, start = androidx.compose.ui.geometry.Offset(x, 0f), end = androidx.compose.ui.geometry.Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(gridColor, start = androidx.compose.ui.geometry.Offset(0f, y), end = androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }
}

@Composable
private fun CyberHeader(scanning: Boolean, onNewScan: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "META//TRACE",
                    color = TextMain,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.width(8.dp))
                PulseDot(scanning)
            }
            Text(
                if (scanning) "DEEP PARSER ACTIVE" else "IMAGE FORENSICS CONSOLE · M3",
                color = if (scanning) Cyan else TextDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 1.3.sp
            )
        }
        Surface(
            color = PanelRaised,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .border(1.dp, Line, RoundedCornerShape(12.dp))
                .clickable(onClick = onNewScan)
        ) {
            Text(
                "+ NEW SCAN",
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                color = Acid,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun PulseDot(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = if (active) .25f else .7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (active) 500 else 1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha"
    )
    Box(
        Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background((if (active) Cyan else Acid).copy(alpha = alpha))
    )
}

@Composable
private fun OverviewScreen(
    status: ScanStatus,
    report: ScanReport?,
    preview: androidx.compose.ui.graphics.ImageBitmap?,
    error: String?,
    onSelect: () -> Unit,
    onClear: () -> Unit,
    onOpenIntel: () -> Unit
) {
    when (status) {
        ScanStatus.IDLE -> EmptyScanner(onSelect)
        ScanStatus.SCANNING -> ScanningConsole(preview)
        ScanStatus.ERROR -> ErrorConsole(error, onSelect)
        ScanStatus.COMPLETE -> if (report != null) {
            ReportOverview(report, preview, onSelect, onClear, onOpenIntel)
        }
    }
}

@Composable
private fun EmptyScanner(onSelect: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = Panel.copy(alpha = .82f),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Acid.copy(alpha = .25f), RoundedCornerShape(26.dp))
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text("// AUTHORIZED IMAGE ANALYSIS", style = terminalLabel())
                    Spacer(Modifier.height(22.dp))
                    ScannerGlyph()
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "DROP THE FILE.\nTRACE THE SIGNAL.",
                        color = TextMain,
                        fontWeight = FontWeight.Black,
                        fontSize = 31.sp,
                        lineHeight = 33.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Deep metadata extraction for EXIF, XMP, IPTC, ICC, maker notes, container structure and embedded GPS intelligence — processed locally.",
                        color = TextDim,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(22.dp))
                    CyberButton("SELECT IMAGE", onSelect)
                    Spacer(Modifier.height(13.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniBadge("NO CLOUD")
                        MiniBadge("LOCAL ONLY")
                    }
                    Spacer(Modifier.height(7.dp))
                    MiniBadge("NO LOCATION / BROAD STORAGE PERMISSION")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureTile("DEEP", "TAG\nENGINE", Modifier.weight(1f))
                FeatureTile("GPS", "PRIVACY\nINTEL", Modifier.weight(1f))
                FeatureTile("HASH", "FILE\nIDENTITY", Modifier.weight(1f))
            }
        }
        item {
            ConsoleNote("Use only on files you lawfully possess or are authorized to inspect. Metadata can be missing or stripped; findings describe the selected file and are not automatic proof of authenticity.")
        }
    }
}

@Composable
private fun ScannerGlyph() {
    val transition = rememberInfiniteTransition(label = "scanner")
    val sweep by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    Box(
        Modifier
            .size(116.dp)
            .background(Brush.radialGradient(listOf(Acid.copy(.12f), Color.Transparent)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Acid.copy(.26f), style = Stroke(width = 1.2.dp.toPx()))
            drawCircle(Cyan.copy(.20f), radius = size.minDimension * .32f, style = Stroke(width = 1.dp.toPx()))
            val y = size.height * sweep
            drawLine(Cyan.copy(.85f), androidx.compose.ui.geometry.Offset(13.dp.toPx(), y), androidx.compose.ui.geometry.Offset(size.width - 13.dp.toPx(), y), strokeWidth = 1.2.dp.toPx())
        }
        Text("M/T", color = Acid, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 22.sp)
    }
}

@Composable
private fun ScanningConsole(preview: androidx.compose.ui.graphics.ImageBitmap?) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            if (preview != null) {
                Image(
                    bitmap = preview,
                    contentDescription = null,
                    modifier = Modifier
                        .size(150.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, Cyan.copy(.4f), RoundedCornerShape(22.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(22.dp))
            }
            CircularProgressIndicator(color = Acid, trackColor = Line, strokeWidth = 3.dp)
            Spacer(Modifier.height(18.dp))
            Text("DEEP SCAN IN PROGRESS", color = Acid, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("SIGNATURE → CONTAINERS → EXIF → XMP → GPS → RISK", style = terminalLabel(TextDim))
        }
    }
}

@Composable
private fun ErrorConsole(error: String?, onSelect: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.padding(20.dp).border(1.dp, Danger.copy(.4f), RoundedCornerShape(22.dp))) {
            Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SCAN ABORTED", color = Danger, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                Text(error ?: "Unknown parser error", color = TextDim)
                Spacer(Modifier.height(18.dp))
                CyberButton("TRY ANOTHER FILE", onSelect)
            }
        }
    }
}

@Composable
private fun ReportOverview(
    report: ScanReport,
    preview: androidx.compose.ui.graphics.ImageBitmap?,
    onSelect: () -> Unit,
    onClear: () -> Unit,
    onOpenIntel: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FileHero(report, preview) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("TAGS", report.tags.size.toString(), Modifier.weight(1f))
                MetricCard("DIR", report.directories.toString(), Modifier.weight(1f))
                MetricCard("GPS", if (report.gps != null) "YES" else "NO", Modifier.weight(1f), if (report.gps != null) Amber else Acid)
                MetricCard("MS", report.durationMs.toString(), Modifier.weight(1f))
            }
        }
        item { PrivacyCard(report, onOpenIntel) }
        item { CoverageStrip(report) }
        if (report.gps != null) item { GpsQuickCard(report.gps, onOpenIntel) }
        if (report.parserErrors.isNotEmpty()) item {
            ConsoleNote("Parser reported ${report.parserErrors.size} recoverable issue(s). Open RAW to inspect them; extracted results are still preserved.", Danger)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CyberButton("SCAN ANOTHER", onSelect, Modifier.weight(1f))
                GhostButton("CLEAR", onClear, Modifier.weight(.55f))
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}

@Composable
private fun FileHero(report: ScanReport, preview: androidx.compose.ui.graphics.ImageBitmap?) {
    Surface(
        color = Panel.copy(alpha = .9f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(22.dp))
    ) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PanelRaised),
                contentAlignment = Alignment.Center
            ) {
                if (preview != null) {
                    Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(report.file.detectedFormat.take(4), color = Acid, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("TARGET ACQUIRED", style = terminalLabel(Acid))
                Spacer(Modifier.height(6.dp))
                Text(report.file.displayName, color = TextMain, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp))
                Text(
                    listOfNotNull(
                        report.file.detectedFormat,
                        report.file.width?.let { w -> report.file.height?.let { h -> "${w}×${h}" } },
                        humanBytes(report.file.sizeBytes)
                    ).joinToString("  ·  "),
                    terminalLabel(TextDim)
                )
                Spacer(Modifier.height(7.dp))
                Text("SHA256  ${report.file.sha256.take(18)}…", style = terminalLabel(Cyan))
            }
        }
    }
}

@Composable
private fun PrivacyCard(report: ScanReport, onOpenIntel: () -> Unit) {
    val color = when (report.privacy.level) {
        PrivacyLevel.LOW -> Acid
        PrivacyLevel.MODERATE -> Amber
        PrivacyLevel.HIGH, PrivacyLevel.CRITICAL -> Danger
    }
    Surface(
        color = Panel,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, color.copy(.35f), RoundedCornerShape(22.dp)).clickable(onClick = onOpenIntel)
    ) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("PRIVACY EXPOSURE", style = terminalLabel(color))
                    Spacer(Modifier.height(5.dp))
                    Text(report.privacy.level.name, color = TextMain, fontSize = 23.sp, fontWeight = FontWeight.Black)
                }
                Text("${report.privacy.score}", color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 34.sp)
                Text("/100", color = TextDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Line)) {
                Box(Modifier.fillMaxWidth(report.privacy.score / 100f).fillMaxHeight().background(color))
            }
            Spacer(Modifier.height(11.dp))
            Text(
                report.privacy.signals.firstOrNull()?.detail ?: "No major privacy-sensitive metadata signal detected in the current scan.",
                color = TextDim,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun CoverageStrip(report: ScanReport) {
    val groups = report.tags.groupingBy { it.group }.eachCount()
    Column {
        Text("SIGNAL COVERAGE", modifier = Modifier.padding(start = 2.dp, bottom = 7.dp), style = terminalLabel(TextDim))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TagGroup.entries) { group ->
                val count = groups[group] ?: 0
                Surface(
                    color = if (count > 0) Acid.copy(.08f) else Panel,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.border(1.dp, if (count > 0) Acid.copy(.26f) else Line, RoundedCornerShape(11.dp))
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Text(group.label, style = terminalLabel(if (count > 0) Acid else TextDim))
                        Text(count.toString(), color = if (count > 0) TextMain else TextDim, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GpsQuickCard(gps: GpsIntel, onOpenIntel: () -> Unit) {
    Surface(
        color = Amber.copy(.07f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, Amber.copy(.35f), RoundedCornerShape(18.dp)).clickable(onClick = onOpenIntel)
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GPS SIGNAL PRESENT", style = terminalLabel(Amber))
                Spacer(Modifier.height(4.dp))
                Text("${gps.latitude.format(6)}, ${gps.longitude.format(6)}", color = TextMain, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
            Text("OPEN ›", style = terminalLabel(Amber))
        }
    }
}

@Composable
private fun IntelScreen(report: ScanReport?) {
    if (report == null) return
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("INTELLIGENCE LAYER", color = TextMain, fontWeight = FontWeight.Black, fontSize = 24.sp)
            Text("GPS + privacy-sensitive traces", style = terminalLabel(TextDim))
        }
        item { PrivacyCard(report, {}) }
        if (report.gps != null) {
            item {
                GpsIntelCard(
                    gps = report.gps,
                    onCopy = { clipboard.setText(AnnotatedString("${report.gps.latitude}, ${report.gps.longitude}")) },
                    onMap = { openMap(context, report.gps) }
                )
            }
        } else {
            item {
                Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(22.dp))) {
                    Column(Modifier.padding(20.dp)) {
                        Text("GPS // ABSENT", color = Acid, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 21.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("No embedded latitude/longitude was detected. This does not reveal where the image was taken; the metadata may never have existed or may have been stripped.", color = TextDim, lineHeight = 19.sp)
                    }
                }
            }
        }
        item {
            Text("EXPOSURE SIGNALS", style = terminalLabel(TextDim))
        }
        if (report.privacy.signals.isEmpty()) {
            item { ConsoleNote("No major identity/location privacy signal detected by the M3 ruleset.") }
        } else {
            items(report.privacy.signals) { signal ->
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(16.dp))) {
                    Row(Modifier.padding(14.dp)) {
                        Text("+${signal.weight}", color = Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, modifier = Modifier.width(42.dp))
                        Column {
                            Text(signal.title, color = TextMain, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(signal.detail, color = TextDim, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GpsIntelCard(gps: GpsIntel, onCopy: () -> Unit, onMap: () -> Unit) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, Amber.copy(.38f), RoundedCornerShape(24.dp))
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GPS // LOCK", style = terminalLabel(Amber))
                    Text("COORDINATE INTELLIGENCE", color = TextMain, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
                Surface(color = Amber.copy(.12f), shape = RoundedCornerShape(10.dp)) {
                    Text("EMBEDDED", modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), color = Amber, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            CoordinateField("LATITUDE", gps.latitude.format(7))
            CoordinateField("LONGITUDE", gps.longitude.format(7))
            gps.altitudeMeters?.let { CoordinateField("ALTITUDE", "${it.format(2)} m") }
            gps.directionDegrees?.let { CoordinateField("DIRECTION", "${it.format(2)}°") }
            gps.dateStamp?.let { CoordinateField("GPS DATE", it) }
            gps.timeStamp?.let { CoordinateField("GPS TIME", it) }
            CoordinateField("SOURCE", gps.source)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("COPY", onCopy, Modifier.weight(1f))
                CyberButton("OPEN MAP", onMap, Modifier.weight(1f), Amber)
            }
        }
    }
}

@Composable
private fun CoordinateField(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = terminalLabel(TextDim))
        SelectionContainer {
            Text(value, color = TextMain, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(Modifier.height(7.dp))
        HorizontalDivider(color = Line)
    }
}

@Composable
private fun RawScreen(report: ScanReport?) {
    if (report == null) return
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("ALL") }
    val groups = listOf("ALL") + TagGroup.entries.map { it.name }
    val filtered = remember(report.tags, query, selected) {
        report.tags.filter { tag ->
            val groupPass = selected == "ALL" || tag.group.name == selected
            val q = query.trim().lowercase()
            val queryPass = q.isEmpty() || "${tag.directory} ${tag.name} ${tag.value}".lowercase().contains(q)
            groupPass && queryPass
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            Text("RAW SIGNAL MATRIX", color = TextMain, fontWeight = FontWeight.Black, fontSize = 24.sp)
            Text("${report.tags.size} extracted entries · ${report.directories} directories", style = terminalLabel(TextDim))
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("search tag / value / directory", color = TextDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Acid,
                    unfocusedBorderColor = Line,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain,
                    cursorColor = Acid,
                    focusedContainerColor = Panel,
                    unfocusedContainerColor = Panel
                )
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(groups) { group ->
                    val active = selected == group
                    Surface(
                        color = if (active) Acid else Panel,
                        contentColor = if (active) Void else TextDim,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, if (active) Acid else Line, RoundedCornerShape(10.dp)).clickable { selected = group }
                    ) {
                        Text(group, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                    }
                }
            }
        }
        item {
            Text("${filtered.size} MATCHES", style = terminalLabel(Cyan))
        }
        items(filtered, key = { "${it.group}:${it.directory}:${it.name}:${it.value.hashCode()}" }) { tag ->
            TagRow(tag)
        }
        if (report.parserErrors.isNotEmpty()) {
            item {
                Text("PARSER EVENTS", modifier = Modifier.padding(top = 8.dp), style = terminalLabel(Danger))
            }
            items(report.parserErrors) { err -> ConsoleNote(err, Danger) }
        }
        item { Spacer(Modifier.height(3.dp)) }
    }
}

@Composable
private fun TagRow(tag: MetadataTag) {
    val accent = when (tag.group) {
        TagGroup.GPS -> Amber
        TagGroup.XMP -> Cyan
        TagGroup.MAKERNOTE -> Color(0xFFC59BFF)
        else -> Acid
    }
    Surface(color = Panel.copy(.92f), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(15.dp))) {
        Column(Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tag.group.label, modifier = Modifier.width(51.dp), style = terminalLabel(accent))
                Text(tag.directory, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = terminalLabel(TextDim))
                tag.tagHex?.let { Text(it, style = terminalLabel(TextDim)) }
            }
            Spacer(Modifier.height(6.dp))
            Text(tag.name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(3.dp))
            SelectionContainer {
                Text(tag.value, color = TextDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun ConsoleBottomBar(selected: ConsoleScreen, onSelect: (ConsoleScreen) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidSoft.copy(.96f))
            .border(1.dp, Line)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ConsoleScreen.entries.forEach { item ->
            val active = item == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .clickable { onSelect(item) }
                    .background(if (active) Acid.copy(.08f) else Color.Transparent)
                    .padding(vertical = 7.dp)
            ) {
                Text(item.glyph, color = if (active) Acid else TextDim, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
                Text(item.label, style = terminalLabel(if (active) Acid else TextDim))
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier, accent: Color = Acid) {
    Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = modifier.border(1.dp, Line, RoundedCornerShape(14.dp))) {
        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 17.sp)
            Text(label, style = terminalLabel(TextDim))
        }
    }
}

@Composable
private fun MiniBadge(text: String) {
    Surface(color = Acid.copy(.06f), shape = RoundedCornerShape(8.dp), modifier = Modifier.border(1.dp, Acid.copy(.16f), RoundedCornerShape(8.dp))) {
        Text(text, modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp), color = Acid, fontFamily = FontFamily.Monospace, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FeatureTile(kicker: String, title: String, modifier: Modifier = Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = modifier.border(1.dp, Line, RoundedCornerShape(16.dp))) {
        Column(Modifier.padding(13.dp)) {
            Text(kicker, style = terminalLabel(Cyan))
            Spacer(Modifier.height(9.dp))
            Text(title, color = TextMain, fontWeight = FontWeight.Black, fontSize = 13.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
private fun ConsoleNote(text: String, accent: Color = Acid) {
    Surface(color = accent.copy(.055f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().border(1.dp, accent.copy(.2f), RoundedCornerShape(14.dp))) {
        Row(Modifier.padding(12.dp)) {
            Text("//", color = accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(8.dp))
            Text(text, color = TextDim, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun CyberButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Color = Acid) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Void)
    ) {
        Text(text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = .8.sp)
    }
}

@Composable
private fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(13.dp),
        modifier = modifier.height(48.dp).border(1.dp, Line, RoundedCornerShape(13.dp)).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = TextMain, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

private fun terminalLabel(color: Color = Acid) = androidx.compose.ui.text.TextStyle(
    color = color,
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 9.sp,
    letterSpacing = .8.sp
)

private fun openMap(context: Context, gps: GpsIntel) {
    val uri = Uri.parse("geo:${gps.latitude},${gps.longitude}?q=${gps.latitude},${gps.longitude}")
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun Double.format(decimals: Int): String = "% .${decimals}f".format(this).trim()

private fun humanBytes(bytes: Long): String {
    if (bytes < 0) return "Unknown"
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB")
    var value = bytes.toDouble()
    var index = -1
    do {
        value /= 1024.0
        index++
    } while (value >= 1024 && index < units.lastIndex)
    return "${(value * 10).roundToInt() / 10.0} ${units[index]}"
}
