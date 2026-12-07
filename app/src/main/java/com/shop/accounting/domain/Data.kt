package com.shop.accounting.domain
import com.shop.accounting.data.*
import kotlin.math.roundToLong

class Data(val customers: List<Customer>, val products: List<Product>, val sales: List<Sale>, val items: List<SaleItem>,
           val expenses: List<Expense>, val debts: List<SupplierDebt>, val payments: List<CustomerPayment>) {
    val custMap: Map<Long, Customer> by lazy { customers.associateBy { it.id } }
    val itemsBySale: Map<Long, List<SaleItem>> by lazy { items.groupBy { it.saleId } }
    val custDebt: Map<Long, Long> by lazy {
        val m = HashMap<Long, Long>()
        sales.forEach { s -> s.customerId?.let { m[it] = (m[it] ?: 0L) + s.total - s.paid } }
        payments.forEach { m[it.customerId] = (m[it.customerId] ?: 0L) - it.amount }
        m
    }
    fun debtOf(id: Long): Long = custDebt[id] ?: 0L
    fun customerName(id: Long?): String = if (id == null) "مشتری متفرقه" else custMap[id]?.name ?: "مشتری حذف‌شده"
    fun income(from: Long, to: Long): Long =
        sales.filter { it.date in from until to }.sumOf { it.paid } + payments.filter { it.date in from until to }.sumOf { it.amount }
    fun spent(from: Long, to: Long): Long = expenses.filter { it.date in from until to }.sumOf { it.amount }
    val receivable: Long by lazy { custDebt.values.filter { it > 0 }.sum() }
    val supplierOwed: Long by lazy { debts.sumOf { it.amount - it.paid } }
    val stockValue: Long by lazy { products.sumOf { (it.stock * it.buyPrice).roundToLong() } }
    val lowStock: List<Product> by lazy { products.filter { it.stock <= it.minStock } }
}
