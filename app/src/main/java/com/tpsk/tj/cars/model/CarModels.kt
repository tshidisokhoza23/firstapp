package com.tpsk.tj.cars.model

enum class CarsTab(val label: String) {
    CARS("Cars"),
    PARTS("Parts")
}

data class CarListing(
    val id: String,
    val title: String,
    val year: Int,
    val make: String,
    val model: String,
    val trim: String,
    val priceZar: Double,
    val mileageKm: Int,
    val transmission: String, // Automatic, Manual
    val fuelType: String, // Petrol, Diesel, Hybrid, Electric
    val bodyType: String, // Hatchback, Sedan, SUV, Bakkie, Coupe
    val location: String,
    val condition: String, // New, Used, Demo
    val sellerType: String, // Verified Dealer, Private Seller
    val sellerName: String,
    val sellerPhone: String = "+27 82 123 4567",
    val imageUrl: String,
    val description: String,
    val isSaved: Boolean = false,
    val isAvailable: Boolean = true
)

data class PartListing(
    val id: String,
    val partName: String,
    val category: String, // Engine & Drivetrain, Brakes & Suspension, Body & Lights, Electronics & Tyres
    val compatibleModels: String,
    val priceZar: Double,
    val condition: String, // New OEM, New Aftermarket, Used / Salvage
    val stockStatus: String, // In Stock, Low Stock, Out of Stock
    val sellerName: String,
    val location: String,
    val sku: String,
    val imageUrl: String,
    val compatibilityNotes: String,
    val sellerPhone: String = "+27 82 987 6543",
    val isSaved: Boolean = false
) {
    val isAvailable: Boolean get() = stockStatus != "Out of Stock"
}
