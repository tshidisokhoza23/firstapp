package com.tpsk.tj.cars.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.tpsk.tj.cars.model.CarListing
import com.tpsk.tj.cars.model.CarsTab
import com.tpsk.tj.cars.model.PartListing
import com.tpsk.tj.cars.ui.viewmodel.CarsViewModel
import com.tpsk.tj.common.ui.components.AppFilterChip
import java.text.NumberFormat
import java.util.Locale

private val BrandBlue = Color(0xFF0077D6)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarsScreen(
    onBack: () -> Unit,
    onChatSeller: (String) -> Unit = {},
    viewModel: CarsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var selectedCard by remember { mutableStateOf<CarListing?>(null) }
    var selectedPart by remember { mutableStateOf<PartListing?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val carFilters = listOf("All", "Under R150k", "Under R300k", "Automatic", "Manual", "SUV / Bakkie")
    val partFilters = listOf("All", "Engine & Drivetrain", "Brakes & Suspension", "Body & Lights", "Electronics & Tyres", "OEM / Aftermarket")

    // Filter Logic
    val filteredCars = remember(uiState.cars, uiState.searchQuery, uiState.selectedCarFilter) {
        uiState.cars.filter { car ->
            val matchesQuery = uiState.searchQuery.isBlank() ||
                    car.title.contains(uiState.searchQuery, ignoreCase = true) ||
                    car.make.contains(uiState.searchQuery, ignoreCase = true) ||
                    car.model.contains(uiState.searchQuery, ignoreCase = true) ||
                    car.location.contains(uiState.searchQuery, ignoreCase = true)

            val matchesFilter = when (uiState.selectedCarFilter) {
                "Under R150k" -> car.priceZar <= 150000.0
                "Under R300k" -> car.priceZar <= 300000.0
                "Automatic" -> car.transmission.equals("Automatic", ignoreCase = true)
                "Manual" -> car.transmission.equals("Manual", ignoreCase = true)
                "SUV / Bakkie" -> car.bodyType.equals("SUV", ignoreCase = true) || car.bodyType.equals("Bakkie", ignoreCase = true)
                else -> true
            }

            matchesQuery && matchesFilter
        }
    }

    val filteredParts = remember(uiState.parts, uiState.searchQuery, uiState.selectedPartFilter) {
        uiState.parts.filter { part ->
            val matchesQuery = uiState.searchQuery.isBlank() ||
                    part.partName.contains(uiState.searchQuery, ignoreCase = true) ||
                    part.compatibleModels.contains(uiState.searchQuery, ignoreCase = true) ||
                    part.location.contains(uiState.searchQuery, ignoreCase = true)

            val matchesFilter = when (uiState.selectedPartFilter) {
                "OEM / Aftermarket" -> part.condition.contains("OEM", ignoreCase = true) || part.condition.contains("Aftermarket", ignoreCase = true)
                "Engine & Drivetrain", "Brakes & Suspension", "Body & Lights", "Electronics & Tyres" -> part.category.equals(uiState.selectedPartFilter, ignoreCase = true)
                else -> true
            }

            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cars & Spares", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { showCreateSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Post", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Primary Tabs: Cars vs Parts
            TabRow(
                selectedTabIndex = uiState.activeTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = BrandBlue
            ) {
                CarsTab.values().forEach { tab ->
                    Tab(
                        selected = uiState.activeTab == tab,
                        onClick = { viewModel.setTab(tab) },
                        text = {
                            Text(
                                tab.label,
                                fontWeight = if (uiState.activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp
                            )
                        }
                    )
                }
            }

            // Search Bar
            TextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = {
                    Text(
                        if (uiState.activeTab == CarsTab.CARS) "Search Polo, Hilux, Sandton..." else "Search headlights, brake pads, tyres...",
                        fontSize = 13.sp
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            // Compact Filter Chips
            val activeFilters = if (uiState.activeTab == CarsTab.CARS) carFilters else partFilters
            val selectedFilter = if (uiState.activeTab == CarsTab.CARS) uiState.selectedCarFilter else uiState.selectedPartFilter

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                activeFilters.forEach { filter ->
                    val isSelected = selectedFilter == filter
                    AppFilterChip(
                        text = filter,
                        isSelected = isSelected,
                        onClick = {
                            if (uiState.activeTab == CarsTab.CARS) viewModel.setCarFilter(filter)
                            else viewModel.setPartFilter(filter)
                        },
                        horizontalPadding = 10.dp,
                        fontSize = 12.sp
                    )
                }
            }

            // Main Content Area with PullToRefresh & Error Handling
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    uiState.errorMessage != null || uiState.isSimulatedError -> {
                        // Error State
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                uiState.errorMessage ?: "Something went wrong loading listings.",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.refresh() },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                Text("Retry")
                            }
                        }
                    }

                    uiState.activeTab == CarsTab.CARS && filteredCars.isEmpty() -> {
                        EmptyListState(
                            message = if (uiState.searchQuery.isBlank() && uiState.selectedCarFilter == "All") "No car listings available." else "No cars match your search & filter settings.",
                            onReset = { viewModel.resetFilters() }
                        )
                    }

                    uiState.activeTab == CarsTab.PARTS && filteredParts.isEmpty() -> {
                        EmptyListState(
                            message = if (uiState.searchQuery.isBlank() && uiState.selectedPartFilter == "All") "No auto parts available." else "No parts match your search & filter settings.",
                            onReset = { viewModel.resetFilters() }
                        )
                    }

                    uiState.activeTab == CarsTab.CARS -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredCars, key = { it.id }) { car ->
                                CarListingCard(
                                    car = car,
                                    onClick = { selectedCard = car },
                                    onSaveToggle = { viewModel.toggleSaveCar(car.id) }
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredParts, key = { it.id }) { part ->
                                PartListingCard(
                                    part = part,
                                    onClick = { selectedPart = part },
                                    onSaveToggle = { viewModel.toggleSavePart(part.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail Sheets
    if (selectedCard != null) {
        CarDetailSheet(
            car = selectedCard!!,
            onDismiss = { selectedCard = null },
            onSaveToggle = { viewModel.toggleSaveCar(selectedCard!!.id) },
            onChatSeller = { onChatSeller(selectedCard!!.sellerName) }
        )
    }

    if (selectedPart != null) {
        PartDetailSheet(
            part = selectedPart!!,
            onDismiss = { selectedPart = null },
            onSaveToggle = { viewModel.toggleSavePart(selectedPart!!.id) },
            onChatSeller = { onChatSeller(selectedPart!!.sellerName) }
        )
    }

    if (showCreateSheet) {
        CreateListingSheet(
            activeTab = uiState.activeTab,
            onDismiss = { showCreateSheet = false },
            onCreateCar = { car ->
                viewModel.createCarListing(car)
                showCreateSheet = false
            },
            onCreatePart = { part ->
                viewModel.createPartListing(part)
                showCreateSheet = false
            }
        )
    }
}

@Composable
fun EmptyListState(message: String, onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.DirectionsCar,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onReset) {
            Text("Reset Filters")
        }
    }
}

@Composable
fun CarListingCard(
    car: CarListing,
    onClick: () -> Unit,
    onSaveToggle: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box {
                AsyncImage(
                    model = car.imageUrl,
                    contentDescription = car.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    contentScale = ContentScale.Crop
                )
                // Seller Type Badge
                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .padding(8.dp)
                        .align(Alignment.TopStart)
                ) {
                    Text(
                        text = car.sellerType,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Save Bookmark Icon
                IconButton(
                    onClick = onSaveToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = if (car.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (car.isSaved) BrandBlue else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = car.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = formatZar(car.priceZar),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlue
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Specs Pill Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SpecChip("${car.mileageKm} km")
                    SpecChip(car.transmission)
                    SpecChip(car.fuelType)
                    SpecChip(car.condition)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = car.location,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PartListingCard(
    part: PartListing,
    onClick: () -> Unit,
    onSaveToggle: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = part.imageUrl,
                contentDescription = part.partName,
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StockBadge(part.stockStatus)
                    IconButton(onClick = onSaveToggle, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (part.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save",
                            tint = if (part.isSaved) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = part.partName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = part.compatibleModels,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatZar(part.priceZar),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandBlue
                    )
                    Text(
                        text = part.condition,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SpecChip(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StockBadge(status: String) {
    val color = when (status) {
        "In Stock" -> Color(0xFF4CAF50)
        "Low Stock" -> Color(0xFFFF9800)
        else -> Color(0xFFF44336)
    }

    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = status,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarDetailSheet(
    car: CarListing,
    onDismiss: () -> Unit,
    onSaveToggle: () -> Unit,
    onChatSeller: () -> Unit
) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            AsyncImage(
                model = car.imageUrl,
                contentDescription = car.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = car.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSaveToggle) {
                    Icon(
                        imageVector = if (car.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (car.isSaved) BrandBlue else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = formatZar(car.priceZar),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BrandBlue
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Specifications", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpecChip("${car.mileageKm} km")
                SpecChip(car.transmission)
                SpecChip(car.fuelType)
                SpecChip(car.bodyType)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("Description", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(car.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = BrandBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(car.sellerName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${car.sellerType} • ${car.location}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${car.sellerPhone}"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call")
                }

                Button(
                    onClick = {
                        onDismiss()
                        onChatSeller()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inquire")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartDetailSheet(
    part: PartListing,
    onDismiss: () -> Unit,
    onSaveToggle: () -> Unit,
    onChatSeller: () -> Unit
) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = part.imageUrl,
                    contentDescription = part.partName,
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    StockBadge(part.stockStatus)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(part.partName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(formatZar(part.priceZar), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = BrandBlue)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Compatibility Notes", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(part.compatibilityNotes, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(10.dp))

            Row {
                Text("SKU: ", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(part.sku, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${part.sellerPhone}"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call")
                }

                Button(
                    onClick = {
                        onDismiss()
                        onChatSeller()
                    },
                    enabled = part.isAvailable,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (part.isAvailable) "Inquire" else "Out of Stock")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListingSheet(
    activeTab: CarsTab,
    onDismiss: () -> Unit,
    onCreateCar: (CarListing) -> Unit,
    onCreatePart: (PartListing) -> Unit
) {
    var selectedTab by remember { mutableStateOf(activeTab) }
    var title by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            Text("Create Listing", fontWeight = FontWeight.Bold, fontSize = 20.sp)

            Spacer(modifier = Modifier.height(12.dp))

            TabRow(selectedTabIndex = selectedTab.ordinal) {
                CarsTab.values().forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (selectedTab == CarsTab.CARS) "Title (e.g. 2021 VW Polo Vivo 1.4)" else "Part Name (e.g. Brake Pads)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Price in ZAR (R)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location (e.g. Tembisa, Sandton)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (selectedTab == CarsTab.CARS) {
                        onCreateCar(
                            CarListing(
                                id = "user_car_${System.currentTimeMillis()}",
                                title = title.ifBlank { "Vehicle Listing" },
                                year = 2022,
                                make = title.substringBefore(" "),
                                model = title.substringAfter(" "),
                                trim = "Standard",
                                priceZar = price,
                                mileageKm = 25000,
                                transmission = "Automatic",
                                fuelType = "Petrol",
                                bodyType = "Hatchback",
                                location = location.ifBlank { "Gauteng" },
                                condition = "Used",
                                sellerType = "Private Seller",
                                sellerName = "You",
                                imageUrl = "https://images.unsplash.com/photo-1541899481282-d53bffe3c35d?w=800",
                                description = description.ifBlank { "Clean condition, ready to drive." }
                            )
                        )
                    } else {
                        onCreatePart(
                            PartListing(
                                id = "user_part_${System.currentTimeMillis()}",
                                partName = title.ifBlank { "Auto Part" },
                                category = "Body & Lights",
                                compatibleModels = "Universal",
                                priceZar = price,
                                condition = "New OEM",
                                stockStatus = "In Stock",
                                sellerName = "You",
                                location = location.ifBlank { "Gauteng" },
                                sku = "PART-${System.currentTimeMillis() % 10000}",
                                imageUrl = "https://images.unsplash.com/photo-1511919884226-fd3cad34687c?w=800",
                                compatibilityNotes = description.ifBlank { "Direct fit replacement." }
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && priceText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Post Listing", fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun formatZar(amount: Double): String {
    if (amount <= 0.0) return "Free / Swap"
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "ZA"))
    return formatter.format(amount).replace("ZAR", "R")
}
