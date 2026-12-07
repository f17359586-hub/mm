package com.shop.accounting.features.reports
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shop.accounting.data.*
import com.shop.accounting.domain.Data
import com.shop.accounting.ui.*
import com.shop.accounting.util.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ReportsScreen(vm: ShopVM, back: () -> Unit) {
    val d by vm.data.collectAsState()
    val data = d ?: run { Loading(); return }
    var range by remember { mutableStateOf(1) }
    var custom by remember { mutableStateOf<Pair<Long, Long>?>(null) }; var picking by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val ts = todayStart(); val end = ts + DAY
    val (from, to) = when (range) {
        0 -> ts to end
        1 -> (ts - 6 * DAY) to end
        2 -> persianStart(false) to end
        3 -> persianStart(true) to end
        else -> custom ?: ((ts - 6 * DAY) to end)
    }
    val bks = remember(from, to) { buckets(from, to) }
    val inc = bks.map { data.income(it.from, it.to) }; val exp = bks.map { data.spent(it.from, it.to) }
    val income = inc.sum(); val spent = exp.sum()
    val rangeSales = data.sales.filter { it.date in from until to }
    val saleIds = rangeSales.map { it.id }.toSet()
    val top = data.items.filter { it.saleId in saleIds }.groupBy { it.name }.map { (n, l) -> Triple(n, l.sumOf { (it.price * it.qty).toLong() }, l.sumOf { it.qty }) }.sortedByDescending { it.second }.take(5)
    val debtors = data.customers.filter { data.debtOf(it.id) > 0 }.sortedByDescending { data.debtOf(it.id) }.take(5)
    Column(Modifier.fillMaxSize()) {
        Header("گزارش‌ها", back)
        LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("امروز", "هفته", "ماه", "سال", "دلخواه").forEachIndexed { i, t ->
                        FilterChip(range == i, { if (i == 4) picking = true else range = i }, { Text(t, maxLines = 1) })
                    }
                }
                if (range == 4 && custom != null) Text(fmtDate(from) + " تا " + fmtDate(to - 1), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("درآمد", income, Icons.Filled.TrendingUp, incomeColor(), Modifier.weight(1f)); StatCard("هزینه", spent, Icons.Filled.Receipt, expenseColor(), Modifier.weight(1f)) } }
            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("سود خالص", income - spent, Icons.Filled.AccountBalanceWallet, cs.primary, Modifier.weight(1f)); StatCard("تعداد فروش", rangeSales.size.toLong(), Icons.Filled.ShoppingCart, cs.secondary, Modifier.weight(1f), "فاکتور") } }
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("نمودار درآمد و هزینه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        BarChart(bks.map { it.label }, inc, exp, incomeColor(), expenseColor())
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(incomeColor(), CircleShape)); Spacer(Modifier.width(6.dp)); Text("درآمد", style = MaterialTheme.typography.labelMedium) }
                            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).background(expenseColor(), CircleShape)); Spacer(Modifier.width(6.dp)); Text("هزینه", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("پرفروش‌ترین کالاها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (top.isEmpty()) Text("در این بازه فروشی ثبت نشده", color = cs.onSurfaceVariant)
                        top.forEach { t -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column { Text(t.first); Text("تعداد: " + t.third.qty(), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }; Text(t.second.money(), fontWeight = FontWeight.Bold) } }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("مشتریان بدهکار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (debtors.isEmpty()) Text("بدهکاری وجود ندارد", color = cs.onSurfaceVariant)
                        debtors.forEach { c -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(c.name); Text(data.debtOf(c.id).money(), color = expenseColor(), fontWeight = FontWeight.Bold) } }
                    }
                }
            }
        }
    }
    if (picking) {
        val st = rememberDateRangePickerState()
        Dialog(onDismissRequest = { picking = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(8.dp), shape = RoundedCornerShape(24.dp)) {
                Column {
                    DateRangePicker(st, Modifier.weight(1f), title = { Text("انتخاب بازه", Modifier.padding(16.dp)) })
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { picking = false }) { Text("انصراف") }
                        TextButton(onClick = {
                            val a = st.selectedStartDateMillis; val b = st.selectedEndDateMillis
                            if (a != null && b != null) {
                                custom = dayStart(Instant.ofEpochMilli(a).atZone(ZoneOffset.UTC).toLocalDate()) to dayStart(Instant.ofEpochMilli(b).atZone(ZoneOffset.UTC).toLocalDate()) + DAY
                                range = 4
                            }
                            picking = false
                        }) { Text("تأیید") }
                    }
                }
            }
        }
    }
}
