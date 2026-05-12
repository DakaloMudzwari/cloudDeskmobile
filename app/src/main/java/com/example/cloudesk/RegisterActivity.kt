package com.example.cloudesk

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val firstNameEditText = findViewById<TextInputEditText>(R.id.firstName)
        val lastNameEditText = findViewById<TextInputEditText>(R.id.lastName)
        val emailEditText = findViewById<TextInputEditText>(R.id.email)
        val passwordEditText = findViewById<TextInputEditText>(R.id.password)
        val departmentDropdown = findViewById<AutoCompleteTextView>(R.id.departmentDropdown)
        val roleDropdown = findViewById<AutoCompleteTextView>(R.id.roleDropdown)
        val registerButton = findViewById<Button>(R.id.registerButton)
        val backToLogin = findViewById<TextView>(R.id.backToLogin)

        // Populate Dropdowns
        val departments = arrayOf("Marketing", "Finance", "Operations", "HR", "Sales")
        val departmentAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, departments)
        departmentDropdown.setAdapter(departmentAdapter)

        val roles = arrayOf("Standard User", "Support Technician", "Administrator")
        val roleAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, roles)
        roleDropdown.setAdapter(roleAdapter)

        val db = AppDatabase.getDatabase(this)
        val userDao = db.userDao()

        registerButton.setOnClickListener {
            val firstName = firstNameEditText.text.toString()
            val lastName = lastNameEditText.text.toString()
            val email = emailEditText.text.toString()
            val password = passwordEditText.text.toString()
            val department = departmentDropdown.text.toString()
            val role = when (roleDropdown.text.toString()) {
                "Standard User" -> "user"
                "Support Technician" -> "technician"
                "Administrator" -> "admin"
                else -> "user"
            }

            if (firstName.isNotEmpty() && lastName.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty()) {
                // Check if user already exists
                val existingUser = userDao.getUserByEmail(email)
                if (existingUser != null) {
                    Toast.makeText(this@RegisterActivity, "User already exists with this email", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val user = UserEntity(
                    firstName = firstName,
                    lastName = lastName,
                    email = email,
                    department = department,
                    password = password,
                    role = role
                )
                val id = userDao.insertUser(user)
                if (id > 0) {
                    Toast.makeText(this@RegisterActivity, "Registration Successful", Toast.LENGTH_SHORT).show()
                    finish() // Go back to login
                } else {
                    Toast.makeText(this@RegisterActivity, "Registration Failed", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this@RegisterActivity, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }

        backToLogin.setOnClickListener {
            finish()
        }
    }
}
