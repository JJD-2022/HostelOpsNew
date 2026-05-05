package com.example.hostelops.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hostelops.R
import com.example.hostelops.databinding.ActivityStudentDashboardBinding
import com.example.hostelops.databinding.ItemComplaintBinding
import com.example.hostelops.model.Complaint
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudentDashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStudentDashboardBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val complaints = mutableListOf<Complaint>()
    private lateinit var adapter: ComplaintAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        fetchComplaints()

        binding.addComplaintFab.setOnClickListener {
            startActivity(Intent(this, ComplaintFormActivity::class.java))
        }

        binding.toolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.action_logout) {
                auth.signOut()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                true
            } else false
        }
    }

    private fun setupRecyclerView() {
        adapter = ComplaintAdapter(complaints)
        binding.complaintsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.complaintsRecyclerView.adapter = adapter
    }

    private fun fetchComplaints() {
        val studentId = auth.currentUser?.uid ?: return
        db.collection("complaints")
            .whereEqualTo("studentId", studentId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null) return@addSnapshotListener
                complaints.clear()
                value?.toObjects(Complaint::class.java)?.let { complaints.addAll(it) }
                adapter.notifyDataSetChanged()
            }
    }
}

class ComplaintAdapter(private val complaints: List<Complaint>) :
    RecyclerView.Adapter<ComplaintAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemComplaintBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemComplaintBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val complaint = complaints[position]
        holder.binding.apply {
            categoryText.text = complaint.category
            statusText.text = complaint.status.name
            descriptionText.text = complaint.description
            locationText.text = "${complaint.block}, Floor ${complaint.floor}"
            dateText.text = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(complaint.timestamp))
        }
    }

    override fun getItemCount() = complaints.size
}