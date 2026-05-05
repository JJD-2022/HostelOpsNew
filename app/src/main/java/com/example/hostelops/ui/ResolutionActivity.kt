package com.example.hostelops.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.hostelops.databinding.ActivityResolutionBinding
import com.example.hostelops.model.ComplaintStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream
import java.util.UUID

class ResolutionActivity : AppCompatActivity() {
    private lateinit var binding: ActivityResolutionBinding
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private var imageBitmap: Bitmap? = null
    private var complaintId: String? = null

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data: Intent? = result.data
            imageBitmap = data?.extras?.get("data") as Bitmap
            binding.resolutionImage.setImageBitmap(imageBitmap)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResolutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        complaintId = intent.getStringExtra("complaintId")

        binding.resCaptureButton.setOnClickListener {
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            takePictureLauncher.launch(takePictureIntent)
        }

        binding.doneButton.setOnClickListener {
            resolveComplaint()
        }
    }

    private fun resolveComplaint() {
        val remarks = binding.remarksEditText.text.toString().trim()
        if (imageBitmap == null) {
            Toast.makeText(this, "Proof photo is required", Toast.LENGTH_SHORT).show()
            return
        }

        binding.resProgressBar.visibility = View.VISIBLE
        binding.doneButton.isEnabled = false

        uploadResolutionImage(remarks)
    }

    private fun uploadResolutionImage(remarks: String) {
        val baos = ByteArrayOutputStream()
        imageBitmap!!.compress(Bitmap.CompressFormat.JPEG, 100, baos)
        val data = baos.toByteArray()

        val ref = storage.reference.child("resolutions/${UUID.randomUUID()}.jpg")
        ref.putBytes(data)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { uri ->
                    updateComplaint(uri.toString(), remarks)
                }
            }
            .addOnFailureListener {
                binding.resProgressBar.visibility = View.GONE
                binding.doneButton.isEnabled = true
                Toast.makeText(this, "Image upload failed", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateComplaint(imageUrl: String, remarks: String) {
        val id = complaintId ?: return
        val updates = mapOf(
            "status" to ComplaintStatus.RESOLVED.name,
            "resolutionImageUrl" to imageUrl,
            "staffRemarks" to remarks
        )

        db.collection("complaints").document(id).update(updates)
            .addOnSuccessListener {
                binding.resProgressBar.visibility = View.GONE
                Toast.makeText(this, "Complaint marked as resolved", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                binding.resProgressBar.visibility = View.GONE
                binding.doneButton.isEnabled = true
                Toast.makeText(this, "Failed to update complaint", Toast.LENGTH_SHORT).show()
            }
    }
}