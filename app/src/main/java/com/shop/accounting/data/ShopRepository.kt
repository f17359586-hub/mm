package com.shop.accounting.data
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class ShopRepository(private val db: AppDb) {
    private val dao = db.dao()
    val customers = dao.customers(); val products = dao.products(); val sales = dao.sales(); val items = dao.items()
    val expenses = dao.expenses(); val debts = dao.debts(); val payments = dao.payments()

    suspend fun saveCustomer(c: Customer) = dao.upsertCustomer(c)
    suspend fun deleteCustomer(c: Customer) = dao.deleteCustomer(c)
    suspend fun saveProduct(p: Product) = dao.upsertProduct(p)
    suspend fun deleteProduct(p: Product) = dao.deleteProduct(p)
    suspend fun saveExpense(e: Expense) = dao.upsertExpense(e)
    suspend fun deleteExpense(e: Expense) = dao.deleteExpense(e)
    suspend fun saveDebt(d: SupplierDebt) = dao.upsertDebt(d)
    suspend fun deleteDebt(d: SupplierDebt) = dao.deleteDebt(d)
    suspend fun savePayment(p: CustomerPayment) = dao.insertPayment(p)
    suspend fun saveSale(s: Sale, items: List<SaleItem>) = dao.saveSale(s, items)

    suspend fun payDebt(d: SupplierDebt, amount: Long, now: Long) = db.withTransaction {
        dao.upsertDebt(d.copy(paid = d.paid + amount))
        dao.upsertExpense(Expense(title = "پرداخت بدهی به ${d.supplier}", amount = amount, date = now, category = "debt"))
    }

    suspend fun clearAll() = db.withTransaction { wipe() }
    private suspend fun wipe() {
        dao.clearItems(); dao.clearSales(); dao.clearPayments(); dao.clearCustomers(); dao.clearProducts(); dao.clearExpenses(); dao.clearDebts()
    }

    suspend fun exportJson(): String {
        val o = JSONObject().put("app", "shop-accounting").put("version", 1)
        o.put("customers", JSONArray().also { a -> customers.first().forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("phone", it.phone).put("note", it.note)) } })
        o.put("products", JSONArray().also { a -> products.first().forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("stock", it.stock).put("buy", it.buyPrice).put("sell", it.sellPrice).put("min", it.minStock)) } })
        o.put("sales", JSONArray().also { a -> sales.first().forEach { s ->
            val j = JSONObject().put("id", s.id).put("date", s.date).put("subtotal", s.subtotal).put("discount", s.discount).put("total", s.total).put("paid", s.paid)
            s.customerId?.let { j.put("customerId", it) }; a.put(j) } })
        o.put("items", JSONArray().also { a -> items.first().forEach { i ->
            val j = JSONObject().put("id", i.id).put("saleId", i.saleId).put("name", i.name).put("qty", i.qty).put("price", i.price).put("cost", i.cost)
            i.productId?.let { j.put("productId", it) }; a.put(j) } })
        o.put("expenses", JSONArray().also { a -> expenses.first().forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("amount", it.amount).put("date", it.date).put("category", it.category)) } })
        o.put("debts", JSONArray().also { a -> debts.first().forEach { a.put(JSONObject().put("id", it.id).put("supplier", it.supplier).put("amount", it.amount).put("paid", it.paid).put("date", it.date).put("note", it.note)) } })
        o.put("payments", JSONArray().also { a -> payments.first().forEach { a.put(JSONObject().put("id", it.id).put("customerId", it.customerId).put("amount", it.amount).put("date", it.date).put("note", it.note)) } })
        return o.toString()
    }

    private fun <T> JSONArray.map(f: (JSONObject) -> T): List<T> = (0 until length()).map { f(getJSONObject(it)) }

    suspend fun restoreJson(text: String) {
        val o = JSONObject(text)
        require(o.optString("app") == "shop-accounting") { "invalid backup" }
        val cs = o.getJSONArray("customers").map { Customer(it.getLong("id"), it.getString("name"), it.optString("phone"), it.optString("note")) }
        val ps = o.getJSONArray("products").map { Product(it.getLong("id"), it.getString("name"), it.getDouble("stock"), it.getLong("buy"), it.getLong("sell"), it.getDouble("min")) }
        val ss = o.getJSONArray("sales").map { Sale(it.getLong("id"), if (it.has("customerId")) it.getLong("customerId") else null, it.getLong("date"), it.getLong("subtotal"), it.getLong("discount"), it.getLong("total"), it.getLong("paid")) }
        val its = o.getJSONArray("items").map { SaleItem(it.getLong("id"), it.getLong("saleId"), if (it.has("productId")) it.getLong("productId") else null, it.getString("name"), it.getDouble("qty"), it.getLong("price"), it.getLong("cost")) }
        val es = o.getJSONArray("expenses").map { Expense(it.getLong("id"), it.getString("title"), it.getLong("amount"), it.getLong("date"), it.optString("category")) }
        val ds = o.getJSONArray("debts").map { SupplierDebt(it.getLong("id"), it.getString("supplier"), it.getLong("amount"), it.getLong("paid"), it.getLong("date"), it.optString("note")) }
        val pays = o.getJSONArray("payments").map { CustomerPayment(it.getLong("id"), it.getLong("customerId"), it.getLong("amount"), it.getLong("date"), it.optString("note")) }
        db.withTransaction {
            wipe()
            dao.putCustomers(cs); dao.putProducts(ps); dao.putSales(ss); dao.putExpenses(es); dao.putDebts(ds); dao.putPayments(pays)
            dao.insertItems(its)
        }
    }
}
