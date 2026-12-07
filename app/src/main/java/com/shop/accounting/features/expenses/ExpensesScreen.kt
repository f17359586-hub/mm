package com.shop.accounting.features.expenses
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

@Composable fun ExpensesScreen(vm: ShopVM, back: () -> Unit) {
    val d by vm.data.collectAsState()
    val data = d ?: run { Loading(); return }
    var adding by remember { mutableStateOf(false) }; var deleting by remember { mutableStateOf<Expense?>(null) }
    val cs = MaterialTheme.colorScheme
    val monthTotal = data.spent(persianStart(false), todayStart() + DAY)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header("هزینه‌ها", back)
            LazyColumn(contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { StatCard("جمع هزینه این ماه", monthTotal, Icons.Filled.Receipt, expenseColor(), Modifier.fillMaxWidth()) }
                if (data.expenses.isEmpty()) item { EmptyState(Icons.Filled.Receipt, "هزینه‌ای ثبت نشده", "اجاره، قبض، حقوق و ... را اینجا ثبت کنید") }
                itemsIndexed(data.expenses.take(200), key = { _, e -> e.id }) { i, e ->
                    FadeInItem(i) {
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                            Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(e.title, fontWeight = FontWeight.Bold); Text(fmtDate(e.date), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                                Text(e.amount.money(), color = expenseColor(), fontWeight = FontWeight.Bold)
                                IconButton(onClick = { deleting = e }) { Icon(Icons.Filled.Delete, "حذف") }
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(onClick = { adding = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), icon = { Icon(Icons.Filled.Add, null) }, text = { Text("هزینه جدید") })
    }
    if (adding) {
        var title by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(System.currentTimeMillis()) }; var pick by remember { mutableStateOf(false) }
        var e1 by remember { mutableStateOf<String?>(null) }; var e2 by remember { mutableStateOf<String?>(null) }
        FormSheet("ثبت هزینه", { adding = false }) {
            FormField("عنوان (مثلاً اجاره، برق)", title, { title = it; e1 = null }, error = e1)
            FormField("مبلغ", amount, { amount = it; e2 = null }, money = true, error = e2)
            OutlinedButton(onClick = { pick = true }, Modifier.fillMaxWidth()) { Icon(Icons.Filled.CalendarMonth, null); Spacer(Modifier.width(8.dp)); Text("تاریخ: " + fmtDate(date)) }
            Button(onClick = {
                if (title.isBlank()) e1 = "عنوان را وارد کنید" else if (amount.toMoney() <= 0) e2 = "مبلغ را وارد کنید"
                else { vm.saveExpense(Expense(title = title.trim(), amount = amount.toMoney(), date = date)); adding = false }
            }, Modifier.fillMaxWidth().height(50.dp)) { Text("ثبت") }
        }
        if (pick) ShopDatePickerDialog({ date = it }) { pick = false }
    }
    deleting?.let { e -> ConfirmDialog("حذف هزینه", "«" + e.title + "» حذف شود؟", "حذف", true, { vm.deleteExpense(e) }) { deleting = null } }
}

@Composable fun DebtsScreen(vm: ShopVM, back: () -> Unit) {
    val d by vm.data.collectAsState()
    val data = d ?: run { Loading(); return }
    var adding by remember { mutableStateOf(false) }; var paying by remember { mutableStateOf<SupplierDebt?>(null) }; var deleting by remember { mutableStateOf<SupplierDebt?>(null) }
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header("بدهی به تأمین‌کنندگان", back)
            LazyColumn(contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { StatCard("جمع بدهی‌های باقی‌مانده", data.supplierOwed, Icons.Filled.Storefront, expenseColor(), Modifier.fillMaxWidth()) }
                if (data.debts.isEmpty()) item { EmptyState(Icons.Filled.Storefront, "بدهی ثبت نشده", "بدهی خرید نسیه از تأمین‌کنندگان را اینجا ثبت کنید") }
                itemsIndexed(data.debts, key = { _, x -> x.id }) { i, x ->
                    val rest = x.amount - x.paid
                    FadeInItem(i) {
                        Card(Modifier.fillMaxWidth().clickable(enabled = rest > 0) { paying = x }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text(x.supplier, fontWeight = FontWeight.Bold); Text(fmtDate(x.date) + (if (x.note.isNotBlank()) " • " + x.note else ""), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                                    if (rest > 0) StatusChip("مانده " + rest.money(), expenseColor()) else StatusChip("تسویه", incomeColor())
                                    IconButton(onClick = { deleting = x }) { Icon(Icons.Filled.Delete, "حذف") }
                                }
                                LinearProgressIndicator(progress = { if (x.amount > 0) (x.paid.toFloat() / x.amount).coerceIn(0f, 1f) else 1f }, Modifier.fillMaxWidth())
                                Text("پرداخت‌شده " + x.paid.money() + " از " + x.amount.money(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(onClick = { adding = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), icon = { Icon(Icons.Filled.Add, null) }, text = { Text("بدهی جدید") })
    }
    if (adding) {
        var who by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
        var e1 by remember { mutableStateOf<String?>(null) }; var e2 by remember { mutableStateOf<String?>(null) }
        FormSheet("ثبت بدهی جدید", { adding = false }) {
            FormField("نام تأمین‌کننده", who, { who = it; e1 = null }, error = e1)
            FormField("مبلغ بدهی", amount, { amount = it; e2 = null }, money = true, error = e2)
            FormField("توضیحات", note, { note = it })
            Button(onClick = {
                if (who.isBlank()) e1 = "نام را وارد کنید" else if (amount.toMoney() <= 0) e2 = "مبلغ را وارد کنید"
                else { vm.saveDebt(SupplierDebt(supplier = who.trim(), amount = amount.toMoney(), date = System.currentTimeMillis(), note = note.trim())); adding = false }
            }, Modifier.fillMaxWidth().height(50.dp)) { Text("ثبت") }
        }
    }
    paying?.let { x ->
        val rest = x.amount - x.paid
        var amount by remember { mutableStateOf(rest.toString()) }; var err by remember { mutableStateOf<String?>(null) }
        FormSheet("پرداخت به " + x.supplier, { paying = null }) {
            Text("مانده: " + rest.money() + " تومان")
            FormField("مبلغ پرداخت", amount, { amount = it; err = null }, money = true, error = err)
            Text("پرداخت به‌صورت خودکار در هزینه‌ها ثبت می‌شود.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            Button(onClick = { val a = amount.toMoney(); if (a <= 0) err = "مبلغ را وارد کنید" else if (a > rest) err = "مبلغ از مانده بدهی بیشتر است" else { vm.payDebt(x, a); paying = null } },
                Modifier.fillMaxWidth().height(50.dp)) { Text("پرداخت") }
        }
    }
    deleting?.let { x -> ConfirmDialog("حذف بدهی", "بدهی «" + x.supplier + "» حذف شود؟ (هزینه‌های ثبت‌شده قبلی حذف نمی‌شوند)", "حذف", true, { vm.deleteDebt(x) }) { deleting = null } }
}
