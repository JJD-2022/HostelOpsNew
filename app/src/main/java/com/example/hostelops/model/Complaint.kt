package com.example.hostelops.model

data class Complaint(
    val id: String = "",
    val studentId: String = "",
    val studentEmail: String = "",
    val category: String = "",
    val description: String = "",
    val block: String = "",
    val floor: String = "",
    val status: ComplaintStatus = ComplaintStatus.NOT_SEEN,
    val imageUrl: String? = null,
    val resolutionImageUrl: String? = null,
    val staffRemarks: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val statusHistory: Map<String, Long> = mapOf("NOT_SEEN" to System.currentTimeMillis())
)

enum class ComplaintStatus {
    NOT_SEEN, IN_PROGRESS, RESOLVED
}