package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_steps")
data class DailyStepsEntity(
    @PrimaryKey val dateIso: String,
    val steps: Int,
    val lastSensorTotal: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
