package com.example.hostelops.model

data class User(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val role: UserRole = UserRole.STUDENT
)

enum class UserRole {
    STUDENT, STAFF, ADMIN
}