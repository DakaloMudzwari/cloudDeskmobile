package com.example.cloudesk

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tickets")
data class TicketEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val status: String,
    val priority: String,
    val category: String,
    val created_at: String,
    val userId: Int,
    val assignedTo: String? = null
)
