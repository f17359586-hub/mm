package com.shop.accounting.features.sales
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SalesScreen(vm: ShopVM) {
    val d by vm.data.collectAsState()
    val data = d ?: run { Loading(); return }
    var pickProduct by remember { mutableStateOf(false) }; var pickCustomer by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    val sub = vm.subtotal(); val disc = vm.discount.toMoney().coerceAtMost(sub); val total = sub - disc
    val paid = if (vm.paid.isBlank()) total else vm.paid.toMoney(); val remain = (total - paid).coerceAtLeast(0)
    Column(Modifier.fillMaxSize()) {
        Header("ثبت فروش")
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Card(Modifier.fillMaxWidth().clickable { pickCustomer = true }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Person, null, tint = cs.primary); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text("مشتری", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant); Text(data.customerName(vm.cartCustomer), fontWeight = FontWeight.Bold) }
                        Text("تغییر", color = cs.primary)
                    }
                }
            }
            item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("اقلام فاکتور", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilledTonalButton(onClick = { pickProduct = true }) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("افزودن کالا") }
            } }
            if (vm.cart.isEmpty()) item { EmptyState(Icons.Filled.ShoppingCart, "فاکتور خالی است", "با دکمه «افزودن کالا» اقلام فروش را انتخاب کنید") }
            itemsIndexed(vm.cart) { i, l ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(l.name, fontWeight = FontWeight.Bold); Text(l.price.money() + " × " + l.qty.qty() + " = " + (l.price * l.qty).toLong().money(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                        IconButton(onClick = { if (l.qty > 1) vm.cart[i] = l.copy(qty = l.qty - 1) else vm.cart.removeAt(i) }) { Icon(Icons.Filled.Remove, "کم") }
                        Text(l.qty.qty(), fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            val p = data.products.find { it.id == l.productId }
                            if (p != null && l.qty + 1 > p.stock) error = "موجودی «" + p.name + "» کافی نیست" else { vm.cart[i] = l.copy(qty = l.qty + 1); error = null }
                        }) { Icon(Icons.Filled.Add, "زیاد") }
                        IconButton(onClick = { vm.cart.removeAt(i) }) { Icon(Icons.Filled.Delete, "حذف", tint = cs.error) }
                    }
                }
            }
            item { FormField("تخفیف (اختیاری)", vm.discount, { vm.discount = it }, money = true) }
            item { FormField("مبلغ پرداختی (خالی = پرداخت کامل)", vm.paid, { vm.paid = it }, money = true) }
        }
        Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("جمع اقلام"); Text(sub.money()) }
                if (disc > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("تخفیف"); Text("-" + disc.money(), color = expenseColor()) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("مبلغ نهایی", fontWeight = FontWeight.Bold); AnimatedMoney(total, style = MaterialTheme.typography.titleLarge, color = cs.primary) }
                if (remain > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("باقی‌مانده (بدهی)"); Text(remain.money(), color = expenseColor(), fontWeight = FontWeight.Bold) }
                error?.let { Text(it, color = cs.error, style = MaterialTheme.typography.bodySmall) }
                Button(onClick = { error = vm.submitSale() }, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Filled.Check, null); Spacer(Modifier.width(8.dp)); Text("ثبت فروش", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
    if (pickProduct) {
        var q by remember { mutableStateOf("") }
        FormSheet("انتخاب کالا", { pickProduct = false }) {
            FormField("جستجو", q, { q = it })
            val list = data.products.filter { q.isBlank() || it.name.contains(q, true) }
            if (list.isEmpty()) EmptyState(Icons.Filled.Inventory2, "کالایی پیدا نشد", "ابتدا از بخش انبار کالا اضافه کنید")
            list.forEach { p ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = p.stock > 0) {
                    val idx = vm.cart.indexOfFirst { it.productId == p.id }
                    if (idx >= 0) { if (vm.cart[idx].qty + 1 <= p.stock) vm.cart[idx] = vm.cart[idx].copy(qty = vm.cart[idx].qty + 1) }
                    else vm.cart.add(CartLine(p.id, p.name, 1.0, p.sellPrice, p.buyPrice))
                    pickProduct = false; error = null
                }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(p.name, fontWeight = FontWeight.Bold); Text(p.sellPrice.money() + " تومان", style = MaterialTheme.typography.bodySmall) }
                    StatusChip(if (p.stock <= 0) "ناموجود" else "موجودی " + p.stock.qty(), if (p.stock <= 0) expenseColor() else if (p.stock <= p.minStock) warnColor() else incomeColor())
                }
            }
        }
    }
    if (pickCustomer) {
        var q by remember { mutableStateOf("") }
        FormSheet("انتخاب مشتری", { pickCustomer = false }) {
            FormField("جستجو", q, { q = it })
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { vm.cartCustomer = null; pickCustomer = false }.padding(12.dp)) { Text("مشتری متفرقه (نقدی)", fontWeight = FontWeight.Bold) }
            data.customers.filter { q.isBlank() || it.name.contains(q, true) || it.phone.latinDigits().contains(q.latinDigits()) }.forEach { c ->
                val debt = data.debtOf(c.id)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { vm.cartCustomer = c.id; pickCustomer = false }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(c.name, fontWeight = FontWeight.Bold); if (c.phone.isNotBlank()) Text(c.phone, style = MaterialTheme.typography.bodySmall) }
                    if (debt > 0) StatusChip("بدهکار " + debt.money(), expenseColor())
                }
            }
        }
    }
}
