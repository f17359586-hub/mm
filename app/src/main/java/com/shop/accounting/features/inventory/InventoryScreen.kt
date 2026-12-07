package com.shop.accounting.features.inventory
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

@Composable fun InventoryScreen(vm: ShopVM) {
    val d by vm.data.collectAsState()
    val data = d ?: run { Loading(); return }
    var q by remember { mutableStateOf("") }; var filter by remember { mutableStateOf(0) }
    var editing by remember { mutableStateOf<Product?>(null) }; var adding by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val list = remember(data, q, filter) {
        data.products.filter { (q.isBlank() || it.name.contains(q, true)) && when (filter) { 1 -> it.stock > 0 && it.stock <= it.minStock; 2 -> it.stock <= 0; else -> true } }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header("انبار")
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), placeholder = { Text("جستجوی کالا") },
                leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp))
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("همه", "کم‌موجود", "ناموجود").forEachIndexed { i, t -> FilterChip(filter == i, { filter = i }, { Text(t) }) }
            }
            if (list.isEmpty()) EmptyState(Icons.Filled.Inventory2, if (data.products.isEmpty()) "انبار خالی است" else "کالایی پیدا نشد", if (data.products.isEmpty()) "با دکمه «کالای جدید» شروع کنید" else "")
            LazyColumn(contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(list, key = { _, p -> p.id }) { i, p ->
                    FadeInItem(i) {
                        Card(Modifier.fillMaxWidth().clickable { editing = p }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.Bold)
                                    Text("خرید " + p.buyPrice.money() + " • فروش " + p.sellPrice.money(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                if (p.stock <= 0) StatusChip("ناموجود", expenseColor())
                                else if (p.stock <= p.minStock) StatusChip("کم‌موجود: " + p.stock.qty(), warnColor())
                                else StatusChip(p.stock.qty(), incomeColor())
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(onClick = { adding = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), icon = { Icon(Icons.Filled.Add, null) }, text = { Text("کالای جدید") })
    }
    if (adding) ProductSheet(null, vm) { adding = false }
    editing?.let { ProductSheet(it, vm) { editing = null } }
}

@Composable fun ProductSheet(initial: Product?, vm: ShopVM, onDismiss: () -> Unit) {
    fun s(v: Double) = if (initial == null) "" else if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
    var name by remember { mutableStateOf(initial?.name ?: "") }; var stock by remember { mutableStateOf(s(initial?.stock ?: 0.0)) }
    var buy by remember { mutableStateOf(s((initial?.buyPrice ?: 0L).toDouble())) }; var sell by remember { mutableStateOf(s((initial?.sellPrice ?: 0L).toDouble())) }
    var min by remember { mutableStateOf(s(initial?.minStock ?: 0.0)) }
    var errName by remember { mutableStateOf<String?>(null) }; var errSell by remember { mutableStateOf<String?>(null) }; var confirm by remember { mutableStateOf(false) }
    FormSheet(if (initial == null) "کالای جدید" else "ویرایش کالا", onDismiss) {
        FormField("نام کالا", name, { name = it; errName = null }, error = errName)
        FormField("موجودی", stock, { stock = it }, number = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FormField("قیمت خرید", buy, { buy = it }, Modifier.weight(1f), money = true)
            FormField("قیمت فروش", sell, { sell = it; errSell = null }, Modifier.weight(1f), money = true, error = errSell)
        }
        FormField("حداقل موجودی (برای هشدار)", min, { min = it }, number = true)
        Button(onClick = {
            if (name.isBlank()) errName = "نام کالا را وارد کنید"
            else if (sell.toMoney() <= 0) errSell = "قیمت فروش لازم است"
            else { vm.saveProduct((initial ?: Product(name = "")).copy(name = name.trim(), stock = stock.toNum(), buyPrice = buy.toMoney(), sellPrice = sell.toMoney(), minStock = min.toNum())); onDismiss() }
        }, Modifier.fillMaxWidth().height(50.dp)) { Text("ذخیره") }
        if (initial != null) OutlinedButton(onClick = { confirm = true }, Modifier.fillMaxWidth()) { Text("حذف کالا", color = MaterialTheme.colorScheme.error) }
    }
    if (confirm && initial != null) ConfirmDialog("حذف کالا", "«" + initial.name + "» از انبار حذف شود؟ سوابق فروش قبلی حفظ می‌شود.", "حذف", true, { vm.deleteProduct(initial); onDismiss() }) { confirm = false }
}
