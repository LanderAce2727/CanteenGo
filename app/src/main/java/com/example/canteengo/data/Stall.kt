package com.example.canteengo.data

data class Stall(
    val id: String,
    val name: String,
    val description: String,
    val logoBase64: String = "",
    val active: Boolean = true,
    val isOwner: Boolean = false,
    val canManage: Boolean = isOwner
)

data class StallMenuDraft(
    val name: String,
    val description: String,
    val category: String,
    val priceCentavos: Int,
    val stock: Int,
    val imageBase64: String = ""
)

fun menuPriceCentavos(input: String): Int? = runCatching {
    val amount = input.trim().toBigDecimal().movePointRight(2).intValueExact()
    amount.takeIf { it in 1..100000 }
}.getOrNull()

data class ServerCapabilities(val securePickup: Boolean, val tabuan: Boolean, val accounts: Boolean = false)
