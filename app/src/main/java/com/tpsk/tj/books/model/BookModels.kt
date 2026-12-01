package com.tpsk.tj.books.model

data class BookListing(
    val id: String,
    val title: String,
    val author: String,
    val category: String, // Fiction, Business & Finance, Tech & Coding, Academic & Textbooks, Self-Help, Biographies
    val priceZar: Double, // 0.0 means Free / Swap
    val condition: String, // New, Like New, Good, Fair, Digital / PDF
    val format: String, // Hardcover, Paperback, eBook
    val location: String,
    val sellerName: String,
    val sellerPhone: String = "+27 82 555 1234",
    val imageUrl: String,
    val synopsis: String,
    val isbn: String = "N/A",
    val isAvailable: Boolean = true,
    val isSaved: Boolean = false
) {
    val isFreeOrSwap: Boolean get() = priceZar == 0.0
}
