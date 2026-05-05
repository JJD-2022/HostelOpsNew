package com.example.hostelops.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.databinding.ActivityComplaintFormBinding
import com.example.hostelops.model.Complaint
import com.example.hostelops.model.ComplaintStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream
import java.util.UUID

class ComplaintFormActivity : AppCompatActivity() {
    private lateinit var binding: ActivityComplaintFormBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private var imageBitmap: Bitmap? = null

    private val categories = arrayOf("Plumbing", "Electrical", "Carpentry", "Housekeeping", "Others")
    private val blocks = arrayOf("Block A", "Block B", "Block C", "Block D")
    private val floors = arrayOf("0", "1", "2", "3", "4")

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data: Intent? = result.data
            imageBitmap = data?.extras?.get("data") as Bitmap
            binding.complaintImage.setImageBitmap(imageBitmap)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityComplaintFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDropdowns()

        binding.captureButton.setOnClickListener {
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            takePictureLauncher.launch(takePictureIntent)
        }

        binding.submitButton.setOnClickListener {
            checkForDuplicatesAndSubmit()
        }
    }

    private fun setupDropdowns() {
        val catAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        binding.categoryDropdown.setAdapter(catAdapter)

        val blockAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, blocks)
        binding.blockDropdown.setAdapter(blockAdapter)

        val floorAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, floors)
        binding.floorDropdown.setAdapter(floorAdapter)
    }

    private fun checkForDuplicatesAndSubmit() {
        val category = binding.categoryDropdown.text.toString()
        val description = binding.descriptionEditText.text.toString().trim()
        val block = binding.blockDropdown.text.toString()
        val floor = binding.floorDropdown.text.toString()

        if (category.isEmpty() || description.isEmpty() || block.isEmpty() || floor.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.submitButton.isEnabled = false

        val studentId = auth.currentUser?.uid ?: return
        
        // Simple duplicate detection: check if same student submitted same category in same block/floor in last 1 hour
        val oneHourAgo = System.currentTimeMillis() - 3600000
        db.collection("complaints")
            .whereEqualTo("studentId", studentId)
            .whereEqualTo("category", category)
            .whereEqualTo("block", block)
            .whereEqualTo("floor", floor)
            .whereGreaterThan("timestamp", oneHourAgo)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    binding.progressBar.visibility = View.GONE
                    binding.submitButton.isEnabled = true
                    Toast.makeText(this, "You have already submitted a similar complaint recently.", Toast.LENGTH_LONG).show()
                } else {
                    if (imageBitmap != null) {
                        uploadImageAndSave(category, description, block, floor)
                    } else {
                        saveComplaint(category, description, block, floor, null)
                    }
                }
            }
            .addOnFailureListener {
                // If check fails, proceed anyway or handle error
                if (imageBitmap != null) {
                    uploadImageAndSave(category, description, block, floor)
                } else {
                    saveComplaint(category, description, block, floor, null)
                }
            }
    }

    private fun uploadImageAndSave(category: String, description: String, block: String, floor: String) {
        val baos = ByteArrayOutputStream()
        imageBitmap!!.compress(Bitmap.CompressFormat.JPEG, 100, baos)
        val data = baos.toByteArray()

        val ref = storage.reference.child("complaints/${UUID.randomUUID()}.jpg")
        ref.putBytes(data)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { uri ->
                    saveComplaint(category, description, block, floor, uri.toString())
                }
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                binding.submitButton.isEnabled = true
                Toast.makeText(this, "Image upload failed", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveComplaint(category: String, description: String, block: String, floor: String, imageUrl: String?) {
        val studentId = auth.currentUser?.uid ?: return
        val studentEmail = auth.currentUser?.email ?: ""
        
        val complaintId = db.collection("complaints").document().id
        val complaint = Complaint(
            id = complaintId,
            studentId = studentId,
            studentEmail = studentEmail,
            category = category,
            description = description,
            block = block,
            floor = floor,
            status = ComplaintStatus.NOT_SEEN,
            imageUrl = imageUrl,
            timestamp = System.currentTimeMillis()
        )

        db.collection("complaints").document(complaintId).set(complaint)
            .addOnSuccessListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Complaint submitted successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                binding.submitButton.isEnabled = true
                Toast.makeText(this, "Failed to submit complaint", Toast.LENGTH_SHORT).show()
            }
    }
}