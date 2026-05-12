package com.example.cloudesk

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val welcomeTextView = findViewById<TextView>(R.id.welcomeText)
        val subtitleTextView = findViewById<TextView>(R.id.subtitleText)
        val userName = intent.getStringExtra("USER_NAME") ?: "User"
        val userRole = intent.getStringExtra("USER_ROLE") ?: "user"
        
        val roleTitle = when (userRole) {
            "admin" -> "Admin Dashboard"
            "technician" -> "Technician Dashboard"
            else -> "User Dashboard"
        }
        
        welcomeTextView.text = roleTitle
        subtitleTextView.text = "Welcome, $userName"

        val recyclerView = findViewById<RecyclerView>(R.id.ticketsRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val fabNewTicket = findViewById<FloatingActionButton>(R.id.fabNewTicket)
        
        if (userRole == "user") {
            fabNewTicket.visibility = android.view.View.VISIBLE
            fabNewTicket.setOnClickListener {
                val currentUserId = this@MainActivity.intent.getIntExtra("USER_ID", -1)
                val submitIntent = Intent(this, SubmitTicketActivity::class.java)
                submitIntent.putExtra("USER_ID", currentUserId)
                startActivity(submitIntent)
            }
        } else {
            fabNewTicket.visibility = android.view.View.GONE
        }

        loadTickets(userRole)
    }

    override fun onResume() {
        super.onResume()
        val userRole = intent.getStringExtra("USER_ROLE") ?: "user"
        loadTickets(userRole)
    }

    private fun loadTickets(userRole: String) {
        // Initialize Room DB
        val db = AppDatabase.getDatabase(this)
        val ticketDao = db.ticketDao()

        // Seed data if database is empty (to show it works independently)
        val existingTickets = ticketDao.getAllTickets()
        if (existingTickets.isEmpty()) {
            val seedTickets = listOf(
                TicketEntity("TKT-1001", "Login Issue", "Cannot log in with Google account", "open", "high", "Auth", "2026-05-11", 1),
                TicketEntity("TKT-1002", "Server Error on Save", "Getting 500 error when saving profile", "progress", "medium", "Backend", "2026-05-10", 1),
                TicketEntity("TKT-1003", "UI Alignment", "Buttons are cut off on small screens", "resolved", "low", "UI", "2026-05-09", 1)
            )
            ticketDao.insertTickets(seedTickets)
        }

        val ticketsFromDb = ticketDao.getAllTickets()
        val userId = intent.getIntExtra("USER_ID", -1)
        
        val displayTickets = when (userRole) {
            "user" -> ticketsFromDb.filter { it.userId == userId }
            else -> ticketsFromDb // Admin and Technician see all
        }
        
        // Calculate stats
        val total = displayTickets.size
        val open = displayTickets.count { it.status == "open" || it.status == "progress" }
        val resolved = displayTickets.count { it.status == "resolved" }
        
        // Update views
        findViewById<TextView>(R.id.totalTicketsText).text = total.toString()
        findViewById<TextView>(R.id.openTicketsText).text = open.toString()
        findViewById<TextView>(R.id.resolvedTicketsText).text = resolved.toString()
        
        val recyclerView = findViewById<RecyclerView>(R.id.ticketsRecyclerView)
        recyclerView.adapter = TicketAdapter(displayTickets, userId, userRole)
    }
}
