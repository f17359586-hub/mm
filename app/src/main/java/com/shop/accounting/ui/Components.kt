package com.shop.accounting.ui
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shop.accounting.util.*
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneOffset

@Composable fun Loading() { Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() } }

@Composable fun Header(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } else Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable fun AnimatedMoney(target: Long, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleLarge, color: Color = Color.Unspecified) {
    var shown by remember { mutableStateOf(0L) }
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        val start = shown
        anim.snapTo(0f)
        anim.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) { shown = start + ((target - start) * this.value.toDouble()).toLong() }
        shown = target
    }
    Text(shown.money(), modifier, color = color, style = style, fontWeight = FontWeight.Bold)
}

@Composable fun StatCard(title: String, value: Long, icon: ImageVector, tint: Color, modifier: Modifier = Modifier, unit: String = "تومان") {
    Card(modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp)) {
            Box(Modifier.size(36.dp).background(tint.copy(alpha = .14f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedMoney(value, style = MaterialTheme.typography.titleMedium)
            Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable fun StatusChip(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = .14f)) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable fun EmptyState(icon: ImageVector, title: String, sub: String = "") {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable fun ConfirmDialog(title: String, text: String, confirm: String = "تأیید", danger: Boolean = false, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm, color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun FormSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable fun FormField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(),
                          error: String? = null, money: Boolean = false, number: Boolean = false, singleLine: Boolean = true) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, isError = error != null, singleLine = singleLine,
        supportingText = if (error != null || (money && value.isNotBlank())) { { Text(error ?: (value.toMoney().money() + " تومان")) } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = if (money || number) KeyboardType.Decimal else KeyboardType.Text),
        shape = RoundedCornerShape(14.dp), modifier = modifier)
}

@Composable fun FadeInItem(index: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(minOf(index, 8) * 45L); visible = true }
    AnimatedVisibility(visible, enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 6 }) { content() }
}

@Composable fun BarChart(labels: List<String>, a: List<Long>, b: List<Long>, colorA: Color, colorB: Color, modifier: Modifier = Modifier) {
    val prog = remember { Animatable(0f) }
    LaunchedEffect(a, b) { prog.snapTo(0f); prog.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val mx = maxOf(1L, a.maxOrNull() ?: 0L, b.maxOrNull() ?: 0L).toFloat()
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(180.dp)) {
            val n = labels.size.coerceAtLeast(1); val slot = size.width / n; val bw = slot * 0.32f
            for (g in 0..3) { val y = size.height * g / 3f; drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f) }
            for (i in labels.indices) {
                val x0 = (n - 1 - i) * slot
                val ha = size.height * (a[i] / mx) * prog.value; val hb = size.height * (b[i] / mx) * prog.value
                drawRoundRect(colorA, Offset(x0 + slot * 0.14f, size.height - ha), Size(bw, ha), CornerRadius(6f, 6f))
                drawRoundRect(colorB, Offset(x0 + slot * 0.14f + bw + 2f, size.height - hb), Size(bw, hb), CornerRadius(6f, 6f))
            }
        }
        val step = if (labels.size > 12) 5 else 1
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l -> Text(if (i % step == 0) l else "", Modifier.weight(1f), fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1, softWrap = false) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ShopDatePickerDialog(onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val st = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    DatePickerDialog(onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = {
            st.selectedDateMillis?.let { ms -> onPick(dayStart(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()) + 12 * 3600_000L) }
            onDismiss() }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }) { DatePicker(st) }
}
