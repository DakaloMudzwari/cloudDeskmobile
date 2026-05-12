package com.example.cloudesk

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TicketDetailActivity : AppCompatActivity() {

    private lateinit var commentsRecyclerView: RecyclerView
    private lateinit var commentEditText: TextInputEditText
    private lateinit var addCommentButton: Button
    private lateinit var api: CloudDeskApi
    private var ticketId: String = ""
    private var userId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ticket_detail)

        ticketId = intent.getStringExtra("TKT_ID") ?: ""
        val title = intent.getStringExtra("TKT_TITLE") ?: ""
        val description = intent.getStringExtra("TKT_DESC") ?: ""
        val status = intent.getStringExtra("TKT_STATUS") ?: ""
        val priority = intent.getStringExtra("TKT_PRIORITY") ?: ""
        val category = intent.getStringExtra("TKT_CATEGORY") ?: ""
        val date = intent.getStringExtra("TKT_DATE") ?: ""
        
        userId = intent.getIntExtra("USER_ID", -1)
        val userRole = intent.getStringExtra("USER_ROLE") ?: "user"

        if (ticketId.isEmpty()) {
            Toast.makeText(this, "Invalid Ticket ID", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Bind Views
        findViewById<TextView>(R.id.ticketIdText).text = ticketId
        findViewById<TextView>(R.id.ticketTitleText).text = title
        findViewById<TextView>(R.id.descriptionText).text = description
        findViewById<TextView>(R.id.dateText).text = "Created on $date"
        
        val statusBadge = findViewById<TextView>(R.id.statusBadge)
        statusBadge.text = status.toUpperCase()
        
        // Set badge color based on status
        val colorRes = when (status.toLowerCase()) {
            "open" -> R.color.info
            "progress" -> R.color.warning
            "resolved" -> R.color.success
            else -> R.color.text_muted
        }
        statusBadge.backgroundTintList = getColorStateList(colorRes)

        findViewById<TextView>(R.id.priorityBadge).text = priority.toUpperCase()
        findViewById<TextView>(R.id.categoryBadge).text = category

        commentsRecyclerView = findViewById(R.id.commentsRecyclerView)
        commentsRecyclerView.layoutManager = LinearLayoutManager(this)
        
        commentEditText = findViewById(R.id.commentEditText)
        addCommentButton = findViewById(R.id.addCommentButton)

        val db = AppDatabase.getDatabase(this)
        val ticketDao = db.ticketDao()
        val commentDao = db.commentDao()

        // Role based UI
        val actionsCard = findViewById<MaterialCardView>(R.id.actionsCard)
        val assignLayout = findViewById<TextInputLayout>(R.id.assignLayout)
        val statusLayout = findViewById<TextInputLayout>(R.id.statusLayout)
        val technicianDropdown = findViewById<AutoCompleteTextView>(R.id.technicianDropdown)
        val statusDropdown = findViewById<AutoCompleteTextView>(R.id.statusDropdown)
        val updateButton = findViewById<Button>(R.id.updateButton)

        if (userRole == "admin" || userRole == "technician") {
            actionsCard.visibility = View.VISIBLE
            statusLayout.visibility = View.VISIBLE
            
            val statuses = arrayOf("Open", "In Progress", "Resolved", "Closed")
            val statusAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, statuses)
            statusDropdown.setAdapter(statusAdapter)

            if (userRole == "admin") {
                assignLayout.visibility = View.VISIBLE
                // In a real app, fetch technicians from API
                val technicians = arrayOf("Tech 1", "Tech 2", "Tech 3")
                val techAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, technicians)
                technicianDropdown.setAdapter(techAdapter)
            }
        }

        loadComments()

        addCommentButton.setOnClickListener {
            val content = commentEditText.text.toString()
            if (content.isNotEmpty() && userId != -1) {
                val createdAt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                val userName = "User $userId" // In a real app, get from user profile
                
                val comment = CommentEntity(
                    ticketId = ticketId,
                    userId = userId,
                    userName = userName,
                    content = content,
                    created_at = createdAt
                )
                commentDao.insertComment(comment)
                Toast.makeText(this@TicketDetailActivity, "Comment added", Toast.LENGTH_SHORT).show()
                commentEditText.text?.clear()
                loadComments() // Reload
            }
        }

        updateButton.setOnClickListener {
            val status = when (statusDropdown.text.toString()) {
                "In Progress" -> "progress"
                "Resolved" -> "resolved"
                "Open" -> "open"
                "Closed" -> "closed"
                else -> "open"
            }
            val priority = intent.getStringExtra("TKT_PRIORITY") ?: "medium"
            val assignee = technicianDropdown.text.toString()

            val title = intent.getStringExtra("TKT_TITLE") ?: ""
            val description = intent.getStringExtra("TKT_DESC") ?: ""
            val category = intent.getStringExtra("TKT_CATEGORY") ?: ""
            val date = intent.getStringExtra("TKT_DATE") ?: ""
            val ticketUserId = intent.getIntExtra("TICKET_USER_ID", -1)

            val ticket = TicketEntity(
                id = ticketId,
                title = title,
                description = description,
                status = status,
                priority = priority,
                category = category,
                created_at = date,
                userId = ticketUserId,
                assignedTo = assignee
            )
            
            ticketDao.insertTicket(ticket)
            
            // Add history comment
            val createdAt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            val historyComment = CommentEntity(
                ticketId = ticketId,
                userId = userId,
                userName = "System",
                content = "Status updated to '$status' and assigned to '$assignee'",
                created_at = createdAt
            )
            commentDao.insertComment(historyComment)
            
            Toast.makeText(this, "Ticket updated", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun loadComments() {
        val db = AppDatabase.getDatabase(this)
        val commentDao = db.commentDao()
        val commentsFromDb = commentDao.getCommentsForTicket(ticketId)
        val displayComments = commentsFromDb.map { comment ->
            Comment(comment.id, comment.ticketId, comment.userId, comment.userName, comment.content, comment.created_at)
        }
        commentsRecyclerView.adapter = CommentAdapter(displayComments)
    }
}
