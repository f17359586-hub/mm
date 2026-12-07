package com.shop.accounting.ui
import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shop.accounting.data.*
import com.shop.accounting.domain.Data
import com.shop.accounting.util.toMoney
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

private val Context.dataStore by preferencesDataStore("settings")
private val KEY_THEME = intPreferencesKey("theme")
private val KEY_SHOP = stringPreferencesKey("shop")

data class CartLine(val productId: Long, val name: String, val qty: Double, val price: Long, val cost: Long)

class ShopVM(app: Application) : AndroidViewModel(app) {
    private val repo = ShopRepository(AppDb.get(app))
    private val store = app.dataStore
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()
    fun say(m: String) { _events.tryEmit(m) }

    @Suppress("UNCHECKED_CAST")
    val data: StateFlow<Data?> = combine<List<Any?>, Data>(repo.customers, repo.products, repo.sales, repo.items, repo.expenses, repo.debts, repo.payments) { a ->
        Data(a[0] as List<Customer>, a[1] as List<Product>, a[2] as List<Sale>, a[3] as List<SaleItem>, a[4] as List<Expense>, a[5] as List<SupplierDebt>, a[6] as List<CustomerPayment>)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val themeMode: StateFlow<Int> = store.data.map { it[KEY_THEME] ?: 0 }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val shopName: StateFlow<String> = store.data.map { it[KEY_SHOP] ?: "" }.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    fun setTheme(m: Int) { viewModelScope.launch { store.edit { it[KEY_THEME] = m } } }
    fun setShopName(n: String) { viewModelScope.launch { store.edit { it[KEY_SHOP] = n.trim() }; say("ذخیره شد") } }

    private fun now() = System.currentTimeMillis()

    // ---- customers
    fun saveCustomer(c: Customer) { viewModelScope.launch { repo.saveCustomer(c); say(if (c.id == 0L) "مشتری اضافه شد" else "تغییرات ذخیره شد") } }
    fun deleteCustomer(c: Customer) { viewModelScope.launch { repo.deleteCustomer(c); say("مشتری حذف شد") } }
    fun addPayment(cid: Long, amount: Long) { viewModelScope.launch { repo.savePayment(CustomerPayment(customerId = cid, amount = amount, date = now())); say("دریافت وجه ثبت شد") } }
    // ---- products
    fun saveProduct(p: Product) { viewModelScope.launch { repo.saveProduct(p); say(if (p.id == 0L) "کالا اضافه شد" else "تغییرات ذخیره شد") } }
    fun deleteProduct(p: Product) { viewModelScope.launch { repo.deleteProduct(p); say("کالا حذف شد") } }
    // ---- expenses & debts
    fun saveExpense(e: Expense) { viewModelScope.launch { repo.saveExpense(e); say("هزینه ثبت شد") } }
    fun deleteExpense(e: Expense) { viewModelScope.launch { repo.deleteExpense(e); say("هزینه حذف شد") } }
    fun saveDebt(d: SupplierDebt) { viewModelScope.launch { repo.saveDebt(d); say("بدهی ثبت شد") } }
    fun deleteDebt(d: SupplierDebt) { viewModelScope.launch { repo.deleteDebt(d); say("بدهی حذف شد") } }
    fun payDebt(d: SupplierDebt, amount: Long) { viewModelScope.launch { repo.payDebt(d, amount, now()); say("پرداخت ثبت شد و به هزینه‌ها اضافه شد") } }

    // ---- sale cart (kept here so it survives tab changes)
    val cart = mutableStateListOf<CartLine>()
    var cartCustomer by mutableStateOf<Long?>(null)
    var discount by mutableStateOf("")
    var paid by mutableStateOf("")
    fun subtotal(): Long = cart.sumOf { (it.price * it.qty).roundToLong() }
    fun clearCart() { cart.clear(); cartCustomer = null; discount = ""; paid = "" }

    /** Returns an error message, or null when the sale was saved. */
    fun submitSale(): String? {
        if (cart.isEmpty()) return "ابتدا حداقل یک کالا به فاکتور اضافه کنید"
        val sub = subtotal(); val disc = discount.toMoney()
        if (disc > sub) return "تخفیف از جمع فاکتور بیشتر است"
        val total = sub - disc
        val p = if (paid.isBlank()) total else paid.toMoney()
        if (p > total) return "مبلغ پرداختی از مبلغ فاکتور بیشتر است"
        if (p < total && cartCustomer == null) return "برای ثبت بدهی، مشتری را انتخاب کنید"
        val lines = cart.toList(); val cid = cartCustomer
        viewModelScope.launch {
            repo.saveSale(Sale(customerId = cid, date = now(), subtotal = sub, discount = disc, total = total, paid = p),
                lines.map { SaleItem(saleId = 0, productId = it.productId, name = it.name, qty = it.qty, price = it.price, cost = it.cost) })
            say("فروش با موفقیت ثبت شد")
        }
        clearCart()
        return null
    }

    // ---- backup
    fun export(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = repo.exportJson()
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
                say("پشتیبان با موفقیت ذخیره شد")
            } catch (e: Exception) { say("ذخیره پشتیبان ناموفق بود") }
        }
    }
    fun restore(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                repo.restoreJson(text); clearCart(); say("اطلاعات با موفقیت بازیابی شد")
            } catch (e: Exception) { say("فایل پشتیبان معتبر نیست؛ اطلاعات تغییری نکرد") }
        }
    }
    fun wipe() { viewModelScope.launch { repo.clearAll(); clearCart(); say("همه اطلاعات پاک شد") } }
}
