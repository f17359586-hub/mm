package com.shop.accounting.data
import androidx.room.*

@Entity
data class Customer(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val phone: String = "", val note: String = "")

@Entity
data class Product(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val stock: Double = 0.0,
                   val buyPrice: Long = 0, val sellPrice: Long = 0, val minStock: Double = 0.0)

@Entity(foreignKeys = [ForeignKey(entity = Customer::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL)],
        indices = [Index("customerId")])
data class Sale(@PrimaryKey(autoGenerate = true) val id: Long = 0, val customerId: Long? = null, val date: Long,
                val subtotal: Long, val discount: Long = 0, val total: Long, val paid: Long)

@Entity(foreignKeys = [ForeignKey(entity = Sale::class, parentColumns = ["id"], childColumns = ["saleId"], onDelete = ForeignKey.CASCADE)],
        indices = [Index("saleId")])
data class SaleItem(@PrimaryKey(autoGenerate = true) val id: Long = 0, val saleId: Long, val productId: Long?,
                    val name: String, val qty: Double, val price: Long, val cost: Long)

@Entity
data class Expense(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val amount: Long, val date: Long, val category: String = "")

@Entity
data class SupplierDebt(@PrimaryKey(autoGenerate = true) val id: Long = 0, val supplier: String, val amount: Long,
                        val paid: Long = 0, val date: Long, val note: String = "")

@Entity(foreignKeys = [ForeignKey(entity = Customer::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.CASCADE)],
        indices = [Index("customerId")])
data class CustomerPayment(@PrimaryKey(autoGenerate = true) val id: Long = 0, val customerId: Long, val amount: Long, val date: Long, val note: String = "")
