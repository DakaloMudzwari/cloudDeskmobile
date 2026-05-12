package com.example.cloudesk

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileOutputStream

class SubmitTicketActivity : AppCompatActivity() {

    private var selectedFileUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_submit_ticket)

        val userId = intent.getIntExtra("USER_ID", -1)
        if (userId == -1) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val titleEditText = findViewById<TextInputEditText>(R.id.ticketTitle)
        val descriptionEditText = findViewById<TextInputEditText>(R.id.ticketDescription)
        val categoryDropdown = findViewById<AutoCompleteTextView>(R.id.categoryDropdown)
        val priorityDropdown = findViewById<AutoCompleteTextView>(R.id.priorityDropdown)
        val submitButton = findViewById<Button>(R.id.submitButton)
        val attachmentBox = findViewById<LinearLayout>(R.id.attachmentBox)
        val attachmentText = findViewById<TextView>(R.id.attachmentText)

        attachmentBox.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "*/*"
            startActivityForResult(intent, 1001)
        }

        // Populate Dropdowns
        val categories = arrayOf("Hardware", "Software", "Network", "Account/Access", "Other")
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        categoryDropdown.setAdapter(categoryAdapter)

        val priorities = arrayOf("Low", "Medium", "High", "Critical")
        val priorityAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, priorities)
        priorityDropdown.setAdapter(priorityAdapter)

        val db = AppDatabase.getDatabase(this)
        val ticketDao = db.ticketDao()

        submitButton.setOnClickListener {
            val title = titleEditText.text.toString()
            val description = descriptionEditText.text.toString()
            val category = categoryDropdown.text.toString()
            val priority = priorityDropdown.text.toString()

            if (title.isNotEmpty() && description.isNotEmpty() && category.isNotEmpty() && priority.isNotEmpty()) {
                
                val id = "TKT-" + (1000..9999).random()
                val createdAt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
                
                val ticket = TicketEntity(
                    id = id,
                    title = title,
                    description = description,
                    status = "open",
                    priority = priority.toLowerCase(),
                    category = category,
                    created_at = createdAt,
                    userId = userId
                )
                
                ticketDao.insertTicket(ticket)
                Toast.makeText(this@SubmitTicketActivity, "Ticket Submitted Successfully", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this@SubmitTicketActivity, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK) {
            val uri = data?.data
            if (uri != null) {
                selectedFileUri = uri
                val attachmentText = findViewById<TextView>(R.id.attachmentText)
                attachmentText.text = getFileName(uri)
            }
        }
    }

    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        result = cursor.getString(index)
                    }
                }
            } finally {
                cursor?.close()
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != null && cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result ?: "file"
    }

    private fun getFileFromUri(uri: Uri): File? {
        val fileName = getFileName(uri)
        val file = File(cacheDir, fileName)
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val outputStream = FileOutputStream(file)
            val buffer = ByteArray(1024)
            var length: Int
            while (inputStream.read(buffer).also { length = it } > 0) {
                outputStream.write(buffer, 0, length)
            }
            outputStream.close()
            inputStream.close()
            return file
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}
