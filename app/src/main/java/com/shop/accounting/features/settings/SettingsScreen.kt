package com.shop.accounting.features.settings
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
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

@Composable fun SettingsScreen(vm: ShopVM, back: () -> Unit) {
    val mode by vm.themeMode.collectAsState(); val shop by vm.shopName.collectAsState()
    var name by remember(shop) { mutableStateOf(shop) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }; var wipe by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { vm.export(it) } }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingRestore = uri }
    val cs = MaterialTheme.colorScheme
    @Composable fun Box2(title: String, content: @Composable ColumnScope.() -> Unit) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); content() }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Header("تنظیمات", back)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Box2("نام فروشگاه") {
                FormField("نام فروشگاه", name, { name = it })
                Button(onClick = { vm.setShopName(name) }) { Text("ذخیره") }
            } }
            item { Box2("نمایش") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("خودکار", "روشن", "تاریک").forEachIndexed { i, t -> FilterChip(mode == i, { vm.setTheme(i) }, { Text(t) }) }
                }
            } }
            item { Box2("پشتیبان‌گیری") {
                Text("تمام اطلاعات در یک فایل ذخیره می‌شود و محل ذخیره را خودتان انتخاب می‌کنید. حذف برنامه، اطلاعات داخل گوشی را پاک می‌کند؛ پس گاهی پشتیبان بگیرید.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Button(onClick = { exporter.launch("shop-backup.json") }, Modifier.fillMaxWidth()) { Icon(Icons.Filled.FileDownload, null); Spacer(Modifier.width(8.dp)); Text("ذخیره پشتیبان") }
                OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, Modifier.fillMaxWidth()) { Icon(Icons.Filled.FileUpload, null); Spacer(Modifier.width(8.dp)); Text("بازیابی از فایل") }
            } }
            item { Box2("منطقه خطر") {
                OutlinedButton(onClick = { wipe = true }, Modifier.fillMaxWidth()) { Icon(Icons.Filled.Delete, null, tint = cs.error); Spacer(Modifier.width(8.dp)); Text("پاک‌کردن همه اطلاعات", color = cs.error) }
            } }
            item { Text("حسابداری مغازه • نسخه ۲٫۰", Modifier.fillMaxWidth().padding(8.dp), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }
        }
    }
    pendingRestore?.let { u -> ConfirmDialog("بازیابی اطلاعات", "اطلاعات فعلی کاملاً با اطلاعات فایل پشتیبان جایگزین می‌شود و قابل بازگشت نیست. ادامه می‌دهید؟", "بازیابی", true, { vm.restore(u) }) { pendingRestore = null } }
    if (wipe) ConfirmDialog("پاک‌کردن همه اطلاعات", "همه مشتریان، کالاها، فروش‌ها و هزینه‌ها حذف می‌شود. ابتدا پشتیبان بگیرید. مطمئن هستید؟", "پاک شود", true, { vm.wipe() }) { wipe = false }
}
