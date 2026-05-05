package com.example.hostelops.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hostelops.R
import com.example.hostelops.databinding.ActivityStaffDashboardBinding
import com.example.hostelops.databinding.ItemComplaintBinding
import com.example.hostelops.model.Complaint
import com.example.hostelops.model.ComplaintStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StaffDashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStaffDashboardBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val complaints = mutableListOf<Complaint>()
    private lateinit var adapter: StaffComplaintAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStaffDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        fetchComplaints(null)

        binding.filterChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            when (checkedIds.firstOrNull()) {
                R.id.chipAll -> fetchComplaints(null)
                R.id.chipNotSeen -> fetchComplaints(ComplaintStatus.NOT_SEEN)
                R.id.chipInProgress -> fetchComplaints(ComplaintStatus.IN_PROGRESS)
                else -> fetchComplaints(null)
            }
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
        adapter = StaffComplaintAdapter(complaints) { complaint ->
            showStatusUpdateDialog(complaint)
        }
        binding.staffRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.staffRecyclerView.adapter = adapter
    }

    private fun fetchComplaints(status: ComplaintStatus?) {
        var query: Query = db.collection("complaints").orderBy("timestamp", Query.Direction.DESCENDING)
        if (status != null) {
            query = query.whereEqualTo("status", status.name)
        }

        query.addSnapshotListener { value, error ->
            if (error != null) return@addSnapshotListener
            complaints.clear()
            value?.toObjects(Complaint::class.java)?.let { complaints.addAll(it) }
            adapter.notifyDataSetChanged()
        }
    }

    private fun showStatusUpdateDialog(complaint: Complaint) {
        val options = arrayOf("NOT_SEEN", "IN_PROGRESS", "RESOLVED")
        AlertDialog.Builder(this)
            .setTitle("Update Status")
            .setItems(options) { _, which ->
                val newStatus = ComplaintStatus.valueOf(options[which])
                if (newStatus == ComplaintStatus.RESOLVED) {
                    val intent = Intent(this, ResolutionActivity::class.java)
                    intent.putExtra("complaintId", complaint.id)
                    startActivity(intent)
                } else {
                    updateStatus(complaint.id, newStatus)
                }
            }
            .show()
    }

    private fun updateStatus(complaintId: String, status: ComplaintStatus) {
        db.collection("complaints").document(complaintId)
            .update("status", status.name)
            .addOnSuccessListener {
                Toast.makeText(this, "Status updated to ${status.name}", Toast.LENGTH_SHORT).show()
            }
    }
}

class StaffComplaintAdapter(
    private val complaints: List<Complaint>,
    private val onItemClick: (Complaint) -> Unit
) : RecyclerView.Adapter<StaffComplaintAdapter.ViewHolder>() {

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
            locationText.text = "${complaint.block}, Floor ${complaint.floor}\nBy: ${complaint.studentEmail}"
            dateText.text = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(complaint.timestamp))
            root.setOnClickListener { onItemClick(complaint) }
        }
    }

    override fun getItemCount() = complaints.size
}