package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StaffEntity::class,
        CatalogItemEntity::class,
        TableEntity::class,
        InvoiceEntity::class,
        KotLogEntity::class,
        CashDrawerEntity::class,
        SupplierDueEntity::class,
        SettingsEntity::class,
        PrinterEntity::class,
        TenantEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class PosDatabase : RoomDatabase() {
    abstract fun posDao(): PosDao

    companion object {
        @Volatile
        private var INSTANCE: PosDatabase? = null

        fun getInstance(context: Context): PosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PosDatabase::class.java,
                    "ledgerpos_db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
