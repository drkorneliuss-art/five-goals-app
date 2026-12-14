package com.shamil.fivegoals.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shamil.fivegoals.content.Source
import com.shamil.fivegoals.data.Goal

val CardShape = RoundedCornerShape(24.dp)
val SmallShape = RoundedCornerShape(16.dp)

@Composable
fun ProgressRing(progress: Float, color: Color, modifier: Modifier = Modifier, size: Dp = 64.dp, stroke: Dp = 7.dp, track: Color = P.c.outline.copy(alpha = 0.6f), content: @Composable BoxScope.() -> Unit = {}) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val d = this.size.minDimension - s
            val tl = Offset((this.size.width - d) / 2, (this.size.height - d) / 2)
            drawArc(track, -90f, 360f, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
            if (p > 0f) drawArc(Brush.sweepGradient(listOf(color.copy(alpha = 0.75f), color, color)), -90f, 360f * p, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun LinearBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp, track: Color = P.c.outline.copy(alpha = 0.5f)) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800, easing = FastOutSlowInEasing), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.8f), color))))
    }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: Dp = 18.dp, color: Color = P.c.surface, content: @Composable ColumnScope.() -> Unit) {
    val m = modifier.fillMaxWidth()
        .shadow(if (P.c.dark) 0.dp else 6.dp, CardShape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
        .clip(CardShape).background(color)
        .border(BorderStroke(1.dp, if (P.c.dark) P.c.outline.copy(alpha = 0.55f) else Color.Transparent), CardShape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(padding)
    Column(m, content = content)
}

@Composable
fun GradientHero(goal: Goal, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val gc = goalColors(goal, P.c.dark)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(gc.brush).padding(22.dp), content = content)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold), color = P.c.textFaint, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun CheckRow(title: String, hint: String, checked: Boolean, color: Color, onToggle: () -> Unit) {
    val bg by animateColorAsState(if (checked) color.copy(alpha = if (P.c.dark) 0.16f else 0.12f) else P.c.surface, label = "rowbg")
    Row(Modifier.fillMaxWidth().clip(SmallShape).background(bg).clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        val circle by animateColorAsState(if (checked) color else Color.Transparent, label = "circle")
        Box(Modifier.size(30.dp).clip(CircleShape).background(circle).border(2.dp, if (checked) color else P.c.outline, CircleShape), contentAlignment = Alignment.Center) {
            if (checked) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (checked) P.c.textDim else P.c.text)
            if (hint.isNotEmpty()) Text(hint, style = MaterialTheme.typography.bodyMedium, color = P.c.textFaint, maxLines = 2)
        }
    }
}

@Composable
fun Tile(title: String, subtitle: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick, padding = 16.dp) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = P.c.textFaint, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun TileGrid(items: List<@Composable (Modifier) -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Max)) {
                row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) color else P.c.surface2, label = "chip")
    Box(Modifier.clip(CircleShape).background(bg).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else P.c.textDim)
    }
}

@Composable
fun ChipRow(options: List<String>, selected: Int, color: Color, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, s -> Chip(s, i == selected, color) { onSelect(i) } }
    }
}

@Composable
fun Modifier.horizontalScrollCompat(): Modifier = this.then(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()))

@Composable
fun BigButton(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White, disabledContainerColor = P.c.surface2)) {
        if (icon != null) { Icon(icon, null); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp))
    }
}

@Composable
fun SoftButton(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.14f)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
fun Expandable(title: String, subtitle: String = "", color: Color, initiallyOpen: Boolean = false, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(initiallyOpen) }
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "rot")
    AppCard(padding = 0.dp) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(36.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = P.c.textFaint)
            }
            trailing?.invoke()
            Icon(Icons.Filled.ExpandMore, null, tint = P.c.textFaint, modifier = Modifier.rotate(rot))
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp), content = content)
        }
    }
}

@Composable
fun Bullet(text: String, color: Color = P.c.textFaint) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Box(Modifier.padding(top = 9.dp).size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp), color = P.c.text)
    }
}

@Composable
fun SourceLinks(sources: List<Source>, color: Color) {
    val uri = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        sources.forEach { s ->
            Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable { runCatching { uri.openUri(s.url) } }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Link, null, tint = color, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.title, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

@Composable
fun Banner(text: String, color: Color, icon: ImageVector = Icons.Filled.Info, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(SmallShape).background(color.copy(alpha = if (P.c.dark) 0.15f else 0.12f)).border(1.dp, color.copy(alpha = 0.35f), SmallShape).padding(14.dp)) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = P.c.text)
    }
}

@Composable
fun CopyButton(text: String, color: Color, label: String = "Копировать") {
    val cb = LocalClipboardManager.current
    var done by remember { mutableStateOf(false) }
    SoftButton(if (done) "Скопировано" else label, color, icon = if (done) Icons.Filled.Check else Icons.Filled.ContentCopy) { cb.setText(AnnotatedString(text)); done = true }
}

@Composable
fun Field(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, number: Boolean = false, singleLine: Boolean = true) {
    OutlinedTextField(value, onChange, label = { Text(label) }, modifier = modifier.fillMaxWidth(), singleLine = singleLine, shape = RoundedCornerShape(14.dp),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = P.c.surface, unfocusedContainerColor = P.c.surface, unfocusedBorderColor = P.c.outline))
}

/** Экран раздела: шапка с кнопкой «назад» и прокручиваемый список. */
@Composable
fun SubScreen(title: String, color: Color, onBack: () -> Unit, subtitle: String = "", content: LazyListScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(P.c.bg)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = P.c.text) }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun BarChart(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier, height: Dp = 150.dp, maxValue: Float? = null, valueLabel: ((Float) -> String)? = null) {
    val max = maxValue ?: (values.maxOrNull()?.takeIf { it > 0f } ?: 1f)
    val anim by animateFloatAsState(1f, tween(700), label = "bars")
    val track = P.c.outline.copy(alpha = 0.35f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val gap = if (n > 14) 3.dp.toPx() else 8.dp.toPx()
            val w = (size.width - gap * (n - 1)) / n
            values.forEachIndexed { i, v ->
                val x = i * (w + gap)
                drawRoundRect(track, Offset(x, 0f), Size(w, size.height), CornerRadius(w / 2.5f))
                val h = size.height * (v / max).coerceIn(0f, 1f) * anim
                if (h > 0f) drawRoundRect(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.6f)), startY = size.height - h, endY = size.height), Offset(x, size.height - h), Size(w, h), CornerRadius(w / 2.5f))
            }
        }
        if (labels.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                labels.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = P.c.textFaint, textAlign = TextAlign.Center, maxLines = 1) }
            }
        }
    }
}

@Composable
fun LineChart(points: List<Pair<Long, Double>>, target: Double, start: Double, color: Color, modifier: Modifier = Modifier) {
    val grid = P.c.outline
    val gold = P.c.gold
    Canvas(modifier.fillMaxWidth().height(180.dp)) {
        val lo = minOf(target, points.minOfOrNull { it.second } ?: target) - 1
        val hi = maxOf(start, points.maxOfOrNull { it.second } ?: start) + 1
        fun y(v: Double) = (size.height * (1 - (v - lo) / (hi - lo))).toFloat()
        for (i in 0..4) { val yy = size.height * i / 4f; drawLine(grid.copy(alpha = 0.4f), Offset(0f, yy), Offset(size.width, yy), 1f) }
        drawLine(gold, Offset(0f, y(target)), Offset(size.width, y(target)), 3f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
        if (points.isEmpty()) return@Canvas
        val d0 = points.first().first; val d1 = points.last().first.coerceAtLeast(d0 + 1)
        fun x(d: Long) = (size.width * (d - d0) / (d1 - d0).toFloat())
        val path = Path()
        points.forEachIndexed { i, (d, v) -> if (i == 0) path.moveTo(x(d), y(v)) else path.lineTo(x(d), y(v)) }
        val fill = Path().apply { addPath(path); lineTo(x(points.last().first), size.height); lineTo(x(d0), size.height); close() }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent)))
        drawPath(path, color, style = Stroke(5f, cap = StrokeCap.Round))
        points.forEach { (d, v) -> drawCircle(color, 7f, Offset(x(d), y(v))); drawCircle(Color.White, 3f, Offset(x(d), y(v))) }
    }
}

@Composable
fun StatPill(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(SmallShape).background(P.c.surface2).padding(horizontal = 12.dp, vertical = 12.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = P.c.textFaint, maxLines = 2)
    }
}

@Composable
fun StreakBadge(days: Int, onDark: Boolean = true) {
    Row(Modifier.clip(CircleShape).background(if (onDark) Color.White.copy(alpha = 0.18f) else P.c.surface2).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.LocalFireDepartment, null, tint = if (onDark) Color.White else Color(0xFFFF8A3D), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(days.toString(), style = MaterialTheme.typography.labelLarge, color = if (onDark) Color.White else P.c.text)
    }
}
