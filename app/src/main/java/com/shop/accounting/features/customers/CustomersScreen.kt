package com.shop.accounting.features.customers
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

@Composable fun CustomersScreen(vm: ShopVM, open: (Long) -> Unit) {
    val d by vm.data.collectAsState()
    val data = d ?: run { Loading(); return }
    var q by remember { mutableStateOf("") }; var adding by remember { mutableStateOf(false) }
    val list = remember(data, q) { data.customers.filter { q.isBlank() || it.name.contains(q, true) || it.phone.latinDigits().contains(q.latinDigits()) } }
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header("مشتریان")
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), placeholder = { Text("جستجوی نام یا شماره تلفن") },
                leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp))
            if (list.isEmpty()) EmptyState(Icons.Filled.People, if (q.isBlank()) "هنوز مشتری ثبت نشده" else "مشتری‌ای پیدا نشد", if (q.isBlank()) "با دکمه «مشتری جدید» شروع کنید" else "")
            LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(list, key = { _, c -> c.id }) { i, c ->
                    val debt = data.debtOf(c.id)
                    FadeInItem(i) {
                        Card(Modifier.fillMaxWidth().clickable { open(c.id) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(44.dp).background(cs.primaryContainer, CircleShape), contentAlignment = Alignment.Center) { Text(c.name.take(1), fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) { Text(c.name, fontWeight = FontWeight.Bold); if (c.phone.isNotBlank()) Text(c.phone, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                                if (debt > 0) StatusChip("بدهکار " + debt.money(), expenseColor()) else StatusChip("تسویه", incomeColor())
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(onClick = { adding = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), icon = { Icon(Icons.Filled.Add, null) }, text = { Text("مشتری جدید") })
    }
    if (adding) CustomerSheet(null, { vm.saveCustomer(it) }) { adding = false }
}

@Composable fun CustomerSheet(initial: Customer?, onSave: (Customer) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }; var phone by remember { mutableStateOf(initial?.phone ?: "") }; var note by remember { mutableStateOf(initial?.note ?: "") }
    var err by remember { mutableStateOf<String?>(null) }
    FormSheet(if (initial == null) "مشتری جدید" else "ویرایش مشتری", onDismiss) {
        FormField("نام مشتری", name, { name = it; err = null }, error = err)
        FormField("شماره تلفن", phone, { phone = it }, number = true)
        FormField("توضیحات", note, { note = it }, singleLine = false)
        Button(onClick = { if (name.isBlank()) err = "نام مشتری را وارد کنید" else { onSave((initial ?: Customer(name = "")).copy(name = name.trim(), phone = phone.trim(), note = note.trim())); onDismiss() } },
            Modifier.fillMaxWidth().height(50.dp)) { Text("ذخیره") }
    }
}

private class Entry(val date: Long, val sale: Sale?, val pay: CustomerPayment?)

@Composable fun CustomerDetailScreen(vm: ShopVM, id: Long, back: () -> Unit) {
    val d by vm.data.collectAsState()
    val data = d ?: run { Loading(); return }
    val c = data.custMap[id]
    if (c == null) { LaunchedEffect(Unit) { back() }; return }
    var editing by remember { mutableStateOf(false) }; var paying by remember { mutableStateOf(false) }; var deleting by remember { mutableStateOf(false) }
    val debt = data.debtOf(id); val cs = MaterialTheme.colorScheme
    val history = remember(data, id) {
        (data.sales.filter { it.customerId == id }.map { Entry(it.date, it, null) } + data.payments.filter { it.customerId == id }.map { Entry(it.date, null, it) }).sortedByDescending { it.date }
    }
    Column(Modifier.fillMaxSize()) {
        Header(c.name, back) {
            IconButton(onClick = { editing = true }) { Icon(Icons.Filled.Edit, "ویرایش") }
            IconButton(onClick = { deleting = true }) { Icon(Icons.Filled.Delete, "حذف", tint = cs.error) }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = if (debt > 0) cs.errorContainer else cs.primaryContainer)) {
                    Column(Modifier.padding(20.dp)) {
                        if (c.phone.isNotBlank()) Text(c.phone, style = MaterialTheme.typography.bodyMedium)
                        if (c.note.isNotBlank()) Text(c.note, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        Text(if (debt > 0) "مانده بدهی" else "وضعیت حساب", style = MaterialTheme.typography.labelLarge)
                        if (debt > 0) { AnimatedMoney(debt, style = MaterialTheme.typography.headlineLarge); Text("تومان") } else Text("تسویه", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { paying = true }, enabled = debt > 0) { Icon(Icons.Filled.Payments, null); Spacer(Modifier.width(8.dp)); Text("ثبت دریافت وجه") }
                    }
                }
            }
            item { Text("تاریخچه خرید و پرداخت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (history.isEmpty()) item { EmptyState(Icons.Filled.Receipt, "سابقه‌ای وجود ندارد") }
            items(history) { e ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Column(Modifier.padding(14.dp)) {
                        if (e.sale != null) {
                            val s = e.sale
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("خرید • " + fmtDate(s.date), fontWeight = FontWeight.Bold); Text(s.total.money()) }
                            Text((data.itemsBySale[s.id] ?: emptyList()).joinToString("، ") { it.name + " ×" + it.qty.qty() }, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            if (s.discount > 0) Text("تخفیف: " + s.discount.money(), style = MaterialTheme.typography.bodySmall)
                            Text("پرداخت‌شده: " + s.paid.money() + (if (s.total > s.paid) " • مانده: " + (s.total - s.paid).money() else ""), style = MaterialTheme.typography.bodySmall)
                        } else if (e.pay != null) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("دریافت وجه • " + fmtDate(e.pay.date), fontWeight = FontWeight.Bold); Text(e.pay.amount.money(), color = incomeColor(), fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
    if (editing) CustomerSheet(c, { vm.saveCustomer(it) }) { editing = false }
    if (deleting) ConfirmDialog("حذف مشتری", "با حذف «" + c.name + "»، سوابق دریافت وجه و بدهی او هم از حساب‌ها حذف می‌شود. ادامه می‌دهید؟", "حذف", true, { vm.deleteCustomer(c) }) { deleting = false }
    if (paying) {
        var amount by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }
        FormSheet("دریافت وجه از " + c.name, { paying = false }) {
            Text("مانده بدهی: " + debt.money() + " تومان", color = cs.onSurfaceVariant)
            FormField("مبلغ دریافتی", amount, { amount = it; err = null }, money = true, error = err)
            Button(onClick = { val a = amount.toMoney(); if (a <= 0) err = "مبلغ را وارد کنید" else if (a > debt) err = "مبلغ از بدهی بیشتر است" else { vm.addPayment(id, a); paying = false } },
                Modifier.fillMaxWidth().height(50.dp)) { Text("ثبت") }
        }
    }
}
