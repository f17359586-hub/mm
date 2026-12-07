package com.shop.accounting.data
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Customer::class, Product::class, Sale::class, SaleItem::class, Expense::class, SupplierDebt::class, CustomerPayment::class],
          version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): ShopDao
    companion object {
        @Volatile private var inst: AppDb? = null
        // For future schema changes: bump version and add .addMigrations(...) here (never wipe user data).
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "shop.db").build().also { inst = it }
        }
    }
}
