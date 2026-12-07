package com.shop.accounting.features.home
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shop.accounting.data.*
import com.shop.accounting.domain.Data
import com.shop.accounting.ui.*
import com.shop.accounting.util.*

@Composable fun HomeScreen(vm: ShopVM) {
    val d by vm.data.collectAsState(); val shop by vm.shopName.collectAsState()
    val data = d ?: run { Loading(); return }
    val cs = MaterialTheme.colorScheme
    val ts = todayStart(); val te = ts + DAY; val ms = persianStart(false)
    val incMonth = data.income(ms, te); val expMonth = data.spent(ms, te)
    val cards = listOf(
        Triple("درآمد امروز", data.income(ts, te), Icons.Filled.TrendingUp to incomeColor()),
        Triple("درآمد این ماه", incMonth, Icons.Filled.Payments to incomeColor()),
        Triple("هزینه این ماه", expMonth, Icons.Filled.Receipt to expenseColor()),
        Triple("سود خالص ماه", incMonth - expMonth, Icons.Filled.AccountBalanceWallet to cs.primary),
        Triple("طلب از مشتریان", data.receivable, Icons.Filled.People to warnColor()),
        Triple("بدهی به تأمین‌کنندگان", data.supplierOwed, Icons.Filled.Storefront to expenseColor()),
        Triple("ارزش موجودی انبار", data.stockValue, Icons.Filled.Inventory2 to cs.secondary))
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(cs.primary, cs.secondary))).padding(22.dp)) {
                Column {
                    Text("سلام" + if (shop.isNotBlank()) "، $shop" else "", color = cs.onPrimary, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))
                    Text("سود خالص این ماه", color = cs.onPrimary.copy(alpha = .8f), style = MaterialTheme.typography.labelLarge)
                    AnimatedMoney(incMonth - expMonth, style = MaterialTheme.typography.headlineLarge, color = cs.onPrimary)
                    Text("تومان", color = cs.onPrimary.copy(alpha = .8f), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        cards.chunked(2).forEachIndexed { i, row ->
            item { FadeInItem(i) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { c -> StatCard(c.first, c.second, c.third.first, c.third.second, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            } } }
        }
        item { FadeInItem(4) { Section("کالاهای کم‌موجود") {
            if (data.lowStock.isEmpty()) Text("همه کالاها موجودی کافی دارند", color = cs.onSurfaceVariant)
            data.lowStock.take(5).forEach { p -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(p.name); StatusChip(if (p.stock <= 0) "ناموجود" else "موجودی " + p.stock.qty(), if (p.stock <= 0) expenseColor() else warnColor()) } }
        } } }
        item { FadeInItem(5) { Section("آخرین فروش‌ها") {
            if (data.sales.isEmpty()) Text("هنوز فروشی ثبت نشده", color = cs.onSurfaceVariant)
            data.sales.take(5).forEach { s -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text(data.customerName(s.customerId)); Text(fmtDate(s.date), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }
                Text(s.total.money(), fontWeight = FontWeight.Bold) } }
        } } }
        item { FadeInItem(6) { Section("آخرین دریافت‌ها") {
            if (data.payments.isEmpty()) Text("هنوز پرداختی ثبت نشده", color = cs.onSurfaceVariant)
            data.payments.take(5).forEach { p -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text(data.customerName(p.customerId)); Text(fmtDate(p.date), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }
                Text(p.amount.money(), fontWeight = FontWeight.Bold, color = incomeColor()) } }
        } } }
    }
}

@Composable fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp)) { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); content() }
    }
}

@Composable fun MoreScreen(go: (String) -> Unit) {
    val items = listOf(Triple("گزارش‌ها", "reports", Icons.Filled.BarChart), Triple("هزینه‌ها", "expenses", Icons.Filled.Receipt),
        Triple("بدهی به تأمین‌کنندگان", "debts", Icons.Filled.Storefront), Triple("تنظیمات و پشتیبان‌گیری", "settings", Icons.Filled.Settings))
    Column(Modifier.fillMaxSize()) {
        Header("بیشتر")
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(items) { i, it -> FadeInItem(i) {
                Card(Modifier.fillMaxWidth().clickable { go(it.second) }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) { Icon(it.third, null, tint = MaterialTheme.colorScheme.primary) }
                        Spacer(Modifier.width(14.dp)); Text(it.first, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    }
                }
            } }
        }
    }
}
