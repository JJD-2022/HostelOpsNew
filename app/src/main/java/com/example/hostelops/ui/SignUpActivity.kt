package com.example.hostelops.ui

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.databinding.ActivitySignUpBinding
import com.example.hostelops.model.User
import com.example.hostelops.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignUpActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySignUpBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRoleDropdown()

        binding.registerButton.setOnClickListener {
            registerUser()
        }

        binding.backToLogin.setOnClickListener {
            finish()
        }
    }

    private fun setupRoleDropdown() {
        val roles = UserRole.values().map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, roles)
        binding.roleDropdown.setAdapter(adapter)
        // Set default value
        binding.roleDropdown.setText(UserRole.STUDENT.name, false)
    }

    private fun registerUser() {
        val name = binding.nameEditText.text.toString().trim()
        val email = binding.regEmailEditText.text.toString().trim()
        val password = binding.regPasswordEditText.text.toString().trim()
        val roleStr = binding.roleDropdown.text.toString()

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (!email.lowercase().endsWith("@psgtech.ac.in")) {
            Toast.makeText(this, "Use institutional email (rollno@psgtech.ac.in)", Toast.LENGTH_SHORT).show()
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = task.result?.user?.uid ?: ""
                    val role = UserRole.valueOf(roleStr)
                    val user = User(uid = uid, email = email, name = name, role = role)
                    
                    db.collection("users").document(uid).set(user)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Registration successful", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, LoginActivity::class.java))
                            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                            finish()
                        }
                } else {
                    Toast.makeText(this, "Registration failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }
}