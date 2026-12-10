package com.example.canteengo.data

data class CustomerProfile(
    val username: String = "",
    val displayName: String = "",
    val studentId: String = "",
    val contactEmail: String = "",
    val phone: String = "",
    val googleEmail: String = "",
    val photoBase64: String = ""
)

data class OrderNotification(
    val number: String,
    val status: String,
    val title: String,
    val message: String,
    val createdAt: Long?,
    val unread: Boolean
) {
    val id: String get() = "$number:$status"
}

data class StaffAccount(
    val id: Long,
    val username: String,
    val name: String,
    val jobTitle: String,
    val email: String,
    val phone: String,
    val active: Boolean
)

data class StaffDraft(
    val username: String,
    val password: String,
    val name: String,
    val jobTitle: String,
    val email: String,
    val phone: String,
    val active: Boolean
)

data class StallMember(val id: Long, val username: String)
