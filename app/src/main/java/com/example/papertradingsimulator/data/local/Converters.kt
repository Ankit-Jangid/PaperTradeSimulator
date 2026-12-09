package com.example.papertradingsimulator.data.local

import androidx.room.TypeConverter
import java.math.BigDecimal

/**
 * Room TypeConverters for lossless persistence of BigDecimal financial values as SQLite TEXT strings.
 */
class Converters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? {
        return value?.toPlainString()
    }

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? {
        return value?.let {
            try {
                BigDecimal(it)
            } catch (e: Exception) {
                BigDecimal.ZERO
            }
        }
    }
}