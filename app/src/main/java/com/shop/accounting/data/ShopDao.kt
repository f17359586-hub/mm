package com.shop.accounting.data
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ShopDao {
    @Query("SELECT * FROM Customer ORDER BY name") abstract fun customers(): Flow<List<Customer>>
    @Query("SELECT * FROM Product ORDER BY name") abstract fun products(): Flow<List<Product>>
    @Query("SELECT * FROM Sale ORDER BY date DESC") abstract fun sales(): Flow<List<Sale>>
    @Query("SELECT * FROM SaleItem") abstract fun items(): Flow<List<SaleItem>>
    @Query("SELECT * FROM Expense ORDER BY date DESC") abstract fun expenses(): Flow<List<Expense>>
    @Query("SELECT * FROM SupplierDebt ORDER BY date DESC") abstract fun debts(): Flow<List<SupplierDebt>>
    @Query("SELECT * FROM CustomerPayment ORDER BY date DESC") abstract fun payments(): Flow<List<CustomerPayment>>

    @Upsert abstract suspend fun upsertCustomer(c: Customer): Long
    @Delete abstract suspend fun deleteCustomer(c: Customer)
    @Upsert abstract suspend fun upsertProduct(p: Product): Long
    @Delete abstract suspend fun deleteProduct(p: Product)
    @Upsert abstract suspend fun upsertExpense(e: Expense): Long
    @Delete abstract suspend fun deleteExpense(e: Expense)
    @Upsert abstract suspend fun upsertDebt(d: SupplierDebt): Long
    @Delete abstract suspend fun deleteDebt(d: SupplierDebt)
    @Insert abstract suspend fun insertPayment(p: CustomerPayment): Long
    @Insert abstract suspend fun insertSale(s: Sale): Long
    @Insert abstract suspend fun insertItems(i: List<SaleItem>)
    @Query("UPDATE Product SET stock = stock - :q WHERE id = :id") abstract suspend fun reduceStock(id: Long, q: Double)

    @Transaction
    open suspend fun saveSale(s: Sale, items: List<SaleItem>) {
        val id = insertSale(s)
        insertItems(items.map { it.copy(saleId = id) })
        items.forEach { line -> line.productId?.let { reduceStock(it, line.qty) } }
    }

    @Insert abstract suspend fun putCustomers(l: List<Customer>)
    @Insert abstract suspend fun putProducts(l: List<Product>)
    @Insert abstract suspend fun putSales(l: List<Sale>)
    @Insert abstract suspend fun putExpenses(l: List<Expense>)
    @Insert abstract suspend fun putDebts(l: List<SupplierDebt>)
    @Insert abstract suspend fun putPayments(l: List<CustomerPayment>)
    @Query("DELETE FROM SaleItem") abstract suspend fun clearItems()
    @Query("DELETE FROM Sale") abstract suspend fun clearSales()
    @Query("DELETE FROM CustomerPayment") abstract suspend fun clearPayments()
    @Query("DELETE FROM Customer") abstract suspend fun clearCustomers()
    @Query("DELETE FROM Product") abstract suspend fun clearProducts()
    @Query("DELETE FROM Expense") abstract suspend fun clearExpenses()
    @Query("DELETE FROM SupplierDebt") abstract suspend fun clearDebts()
}
