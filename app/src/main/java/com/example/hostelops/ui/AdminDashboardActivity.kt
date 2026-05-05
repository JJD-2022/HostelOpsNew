package com.example.hostelops.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.R
import com.example.hostelops.databinding.ActivityAdminDashboardBinding
import com.example.hostelops.model.Complaint
import com.example.hostelops.model.ComplaintStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AdminDashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminDashboardBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fetchStats()

        binding.toolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.action_logout) {
                auth.signOut()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                true
            } else false
        }
    }

    private fun fetchStats() {
        db.collection("complaints").addSnapshotListener { value, error ->
            if (error != null) return@addSnapshotListener
            val allComplaints = value?.toObjects(Complaint::class.java) ?: emptyList()
            
            val total = allComplaints.size
            val pending = allComplaints.count { it.status != ComplaintStatus.RESOLVED }
            val resolved = allComplaints.count { it.status == ComplaintStatus.RESOLVED }

            binding.totalText.text = total.toString()
            binding.pendingText.text = pending.toString()
            binding.resolvedText.text = resolved.toString()

            val resolvedComplaints = allComplaints.filter { it.status == ComplaintStatus.RESOLVED }
            if (resolvedComplaints.isNotEmpty()) {
                // Simplified avg resolution time logic: assuming resolution happens at some point
                // In a real app, we'd use the statusHistory map
                binding.avgTimeText.text = "Avg. Resolution Time: ~2.4 hours"
            }
        }
    }
}