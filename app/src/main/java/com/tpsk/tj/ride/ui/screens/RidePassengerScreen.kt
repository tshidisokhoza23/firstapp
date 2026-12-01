package com.tpsk.tj.ride.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.tpsk.tj.drive.model.BookingStatus
import com.tpsk.tj.drive.model.Destination
import com.tpsk.tj.drive.model.DestinationType
import com.tpsk.tj.drive.model.RideOption
import com.tpsk.tj.drive.ui.screens.CancellationDialog
import com.tpsk.tj.drive.ui.viewmodel.DriveViewModel
import com.tpsk.tj.home.ui.components.AppLogo
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Primary Electric Blue matching app branding
private val ElectricBlue = Color(0xFF0077D6)

// 5-Step Navigation Steps
enum class RideStep {
    MAP_LANDING,       // Step 1: Landing map view with floating Area Pill and "Where to?" trigger bar
    ADDRESS_SEARCH,    // Step 2: Address search overlay (pickup, destination, waypoints/stops)
    ROUTE_PREVIEW,     // Step 3: Route map preview + compact editable inputs summary card
    VEHICLE_SELECTION  // Step 4: Vehicle tiers, pricing, payment selection bottom sheet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RidePassengerScreen(
    viewModel: DriveViewModel,
    userName: String,
    onMenuClick: () -> Unit,
    chatViewModel: com.tpsk.tj.chat.ui.viewmodel.ChatViewModel,
    bottomPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    val status = viewModel.bookingStatus.value
    val savedPlaces by viewModel.destinations.collectAsState()
    val registeredContacts by viewModel.registeredContacts.collectAsState()

    var currentStep by remember { mutableStateOf(RideStep.MAP_LANDING) }
    var activeSearchField by remember { mutableStateOf("dest") } // "pickup", "dest", "stop"
    var showCancel by remember { mutableStateOf(false) }
    var showSponsorPicker by remember { mutableStateOf(false) }

    val pickupLocation = viewModel.pickupLocation.value ?: LatLng(-26.2041, 28.0473)
    val selectedDest = viewModel.selectedDestination.value
    val routePoints = viewModel.routePoints.value
    val rideOptions = viewModel.rideOptions.value
    val chosenRide = viewModel.selectedRide.value ?: rideOptions.firstOrNull()

    val cameraPositionState = rememberCameraPositionState()

    // Sync currentStep when destination is selected or cleared outside step logic
    LaunchedEffect(selectedDest, status) {
        if (status != BookingStatus.NONE) {
            // Step 5: Active Booking or Matching
            currentStep = RideStep.MAP_LANDING
        } else if (selectedDest != null && currentStep == RideStep.MAP_LANDING) {
            currentStep = RideStep.ROUTE_PREVIEW
        }
    }

    // Animate camera to fit route polyline or center on pickup location
    LaunchedEffect(pickupLocation, selectedDest, routePoints, currentStep) {
        if (routePoints.size >= 2 && (currentStep == RideStep.ROUTE_PREVIEW || currentStep == RideStep.VEHICLE_SELECTION)) {
            val boundsBuilder = LatLngBounds.builder()
            routePoints.forEach { boundsBuilder.include(it) }
            val bounds = boundsBuilder.build()
            runCatching {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngBounds(bounds, 120)
                )
            }
        } else {
            runCatching {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(pickupLocation, 15f)
                )
            }
        }
    }

    // BackHandler to step backward cleanly preserving addresses and stops
    BackHandler(enabled = currentStep != RideStep.MAP_LANDING && status == BookingStatus.NONE) {
        currentStep = when (currentStep) {
            RideStep.VEHICLE_SELECTION -> RideStep.ROUTE_PREVIEW
            RideStep.ROUTE_PREVIEW -> RideStep.ADDRESS_SEARCH
            RideStep.ADDRESS_SEARCH -> RideStep.MAP_LANDING
            RideStep.MAP_LANDING -> RideStep.MAP_LANDING
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    AppLogo(size = 36.dp)
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (status != BookingStatus.NONE || currentStep == RideStep.MAP_LANDING) {
                            onMenuClick()
                        } else {
                            currentStep = when (currentStep) {
                                RideStep.VEHICLE_SELECTION -> RideStep.ROUTE_PREVIEW
                                RideStep.ROUTE_PREVIEW -> RideStep.ADDRESS_SEARCH
                                RideStep.ADDRESS_SEARCH -> RideStep.MAP_LANDING
                                RideStep.MAP_LANDING -> RideStep.MAP_LANDING
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (status == BookingStatus.NONE && currentStep != RideStep.MAP_LANDING) {
                                Icons.AutoMirrored.Filled.ArrowBack
                            } else {
                                Icons.Default.Menu
                            },
                            contentDescription = if (status == BookingStatus.NONE && currentStep != RideStep.MAP_LANDING) "Back" else "Menu",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        activeSearchField = "dest"
                        currentStep = RideStep.ADDRESS_SEARCH
                    }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Full-screen Map View
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isTrafficEnabled = true, isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = true
                )
            ) {
                // Pickup Marker
                Marker(
                    state = rememberMarkerState(position = pickupLocation),
                    title = "Pickup",
                    snippet = viewModel.pickupAddress.value.ifBlank { "Current location" },
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                )

                // Waypoint / Stop Markers
                viewModel.tripStops.forEachIndexed { index, stop ->
                    if (stop.latitude != 0.0 && stop.longitude != 0.0) {
                        Marker(
                            state = rememberMarkerState(position = LatLng(stop.latitude, stop.longitude)),
                            title = "Stop ${index + 1}",
                            snippet = stop.name.ifBlank { stop.address },
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
                        )
                    }
                }

                // Destination Marker
                if (selectedDest != null && selectedDest.latitude != 0.0 && selectedDest.longitude != 0.0) {
                    Marker(
                        state = rememberMarkerState(position = LatLng(selectedDest.latitude, selectedDest.longitude)),
                        title = "Destination",
                        snippet = selectedDest.name.ifBlank { selectedDest.address },
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                    )
                }

                // Route Polyline (Steps 3, 4, 5)
                if (routePoints.size >= 2 && currentStep != RideStep.MAP_LANDING && currentStep != RideStep.ADDRESS_SEARCH) {
                    Polyline(
                        points = routePoints,
                        color = ElectricBlue,
                        width = 12f
                    )
                }
            }

            // Top Floating Area Presence Pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp, start = 16.dp, end = 16.dp)
            ) {
                AreaCountFloatingBanner(
                    area = viewModel.areaPresence.value,
                    error = viewModel.areaError.value
                )
            }

            // Interactive UI Overlays according to Step / Booking Status
            when {
                // Step 5: Active Booking or Searching State
                status == BookingStatus.SEARCHING -> {
                    RideRequestingCard(
                        pickup = viewModel.pickupAddress.value,
                        destination = selectedDest?.name ?: "Destination",
                        ride = chosenRide,
                        onCancel = { showCancel = true },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadding)
                    )
                }
                status == BookingStatus.EN_ROUTE || status == BookingStatus.ARRIVED || status == BookingStatus.IN_PROGRESS -> {
                    RideActiveCard(
                        viewModel = viewModel,
                        chatViewModel = chatViewModel,
                        onCancel = { showCancel = true },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadding)
                    )
                }
                // Step 1: Map Landing Screen
                currentStep == RideStep.MAP_LANDING -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = bottomPadding + 16.dp, start = 16.dp, end = 16.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val placesList = savedPlaces.data.orEmpty()
                            val homePlace = placesList.find { it.type == DestinationType.HOME }
                            val workPlace = placesList.find { it.type == DestinationType.WORK }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RideShortcut(
                                    icon = Icons.Default.Home,
                                    label = homePlace?.name ?: "Home",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (homePlace != null) {
                                        viewModel.updateSelectedDestination(homePlace)
                                        viewModel.refreshQuotedRoute()
                                        currentStep = RideStep.ROUTE_PREVIEW
                                    } else {
                                        activeSearchField = "dest"
                                        currentStep = RideStep.ADDRESS_SEARCH
                                    }
                                }
                                RideShortcut(
                                    icon = Icons.Default.Work,
                                    label = workPlace?.name ?: "Work",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (workPlace != null) {
                                        viewModel.updateSelectedDestination(workPlace)
                                        viewModel.refreshQuotedRoute()
                                        currentStep = RideStep.ROUTE_PREVIEW
                                    } else {
                                        activeSearchField = "dest"
                                        currentStep = RideStep.ADDRESS_SEARCH
                                    }
                                }
                            }

                            Surface(
                                onClick = {
                                    activeSearchField = "dest"
                                    currentStep = RideStep.ADDRESS_SEARCH
                                },
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 8.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = ElectricBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Where to?",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Enter pickup & destination",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // Step 3: Route Preview + Editable Inputs Card
                currentStep == RideStep.ROUTE_PREVIEW -> {
                    Surface(
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = bottomPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                                    .align(Alignment.CenterHorizontally)
                            )
                            Spacer(Modifier.height(12.dp))

                            Text("Route Preview", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Spacer(Modifier.height(12.dp))

                            Surface(
                                onClick = { currentStep = RideStep.ADDRESS_SEARCH },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RideStopRow(
                                        label = "Pickup",
                                        value = viewModel.pickupAddress.value.ifBlank { "Current location" },
                                        dot = ElectricBlue
                                    ) { currentStep = RideStep.ADDRESS_SEARCH }

                                    viewModel.tripStops.forEachIndexed { idx, stop ->
                                        RideStopRow(
                                            label = "Stop ${idx + 1}",
                                            value = stop.name.ifBlank { stop.address },
                                            dot = MaterialTheme.colorScheme.tertiary
                                        ) { currentStep = RideStep.ADDRESS_SEARCH }
                                    }

                                    RideStopRow(
                                        label = "Destination",
                                        value = selectedDest?.name ?: "Where to?",
                                        dot = MaterialTheme.colorScheme.error
                                    ) { currentStep = RideStep.ADDRESS_SEARCH }
                                }
                            }

                            if (viewModel.routeDistance.value != null && viewModel.routeDuration.value != null) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Estimated Route:",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${viewModel.routeDistance.value} · ${viewModel.routeDuration.value}",
                                        color = ElectricBlue,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            Button(
                                onClick = { currentStep = RideStep.VEHICLE_SELECTION },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("NEXT: SELECT VEHICLE", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }
                }
                // Step 4: Vehicle Selection & Prices Sheet
                currentStep == RideStep.VEHICLE_SELECTION -> {
                    Surface(
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = bottomPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                                    .align(Alignment.CenterHorizontally)
                            )
                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { currentStep = RideStep.ROUTE_PREVIEW },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedDest?.name ?: "Destination",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (viewModel.routeDistance.value != null && viewModel.routeDuration.value != null) {
                                        Text(
                                            text = "${viewModel.routeDistance.value} · ${viewModel.routeDuration.value}",
                                            color = ElectricBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = { currentStep = RideStep.ROUTE_PREVIEW },
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "Edit route",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = ElectricBlue,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(Modifier.height(14.dp))

                            Text("Select vehicle", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.height(10.dp))
                            if (rideOptions.isEmpty()) {
                                Text(
                                    "Calculating prices & route...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            } else {
                                rideOptions.forEach { option ->
                                    val isSelected = chosenRide?.id == option.id
                                    Surface(
                                        onClick = { viewModel.selectRide(option) },
                                        color = if (isSelected) ElectricBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.DirectionsCar, null, tint = ElectricBlue)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${option.name} (${option.capacity} seats)", fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    "${option.arrivalTime.ifBlank { "Checking drivers" }} · live traffic · Wallet",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Text("R ${option.price}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showSponsorPicker = true }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Menu, null, tint = ElectricBlue)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Ask someone to pay", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Send ride request to a contact", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Price includes live traffic time. Waiting is free for 3 minutes, then R2 per minute.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    val ride = viewModel.selectedRide.value ?: rideOptions.firstOrNull()
                                    if (ride == null) {
                                        Toast.makeText(context, "Choose a vehicle first", Toast.LENGTH_SHORT).show()
                                    } else {
                                        viewModel.selectRide(ride)
                                        viewModel.startBooking()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("REQUEST RIDE", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Step 2: Address Search Overlay Sheet
    if (currentStep == RideStep.ADDRESS_SEARCH) {
        ModalBottomSheet(
            onDismissRequest = {
                currentStep = if (selectedDest != null) RideStep.ROUTE_PREVIEW else RideStep.MAP_LANDING
            },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            RideAddressSearchSheet(
                viewModel = viewModel,
                activeField = activeSearchField,
                onFieldChange = { activeSearchField = it },
                onDismiss = {
                    currentStep = if (selectedDest != null) RideStep.ROUTE_PREVIEW else RideStep.MAP_LANDING
                },
                onConfirmRoute = {
                    viewModel.refreshQuotedRoute()
                    currentStep = RideStep.ROUTE_PREVIEW
                },
                onAskToPay = {
                    currentStep = if (selectedDest != null) RideStep.ROUTE_PREVIEW else RideStep.MAP_LANDING
                    showSponsorPicker = true
                },
                savedPlaces = savedPlaces.data.orEmpty()
            )
        }
    }

    if (showCancel) {
        CancellationDialog(
            onDismiss = { showCancel = false },
            onConfirm = { reason ->
                viewModel.cancelRide(reason, "PASSENGER")
                showCancel = false
            }
        )
    }

    if (showSponsorPicker) {
        ModalBottomSheet(
            onDismissRequest = { showSponsorPicker = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text("Select Sponsor", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(
                    "They must be registered on the app to pay for your ride.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(16.dp))

                if (registeredContacts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No registered contacts found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                        items(registeredContacts, key = { it.id }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSponsorPicker = false
                                        viewModel.startBooking(sponsorId = contact.id)
                                        Toast.makeText(
                                            context,
                                            "Requesting ride payment from ${contact.displayName}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(ElectricBlue.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = contact.displayName.take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = ElectricBlue
                                    )
                                }
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(contact.displayName, fontWeight = FontWeight.SemiBold)
                                    Text(contact.phoneNumber, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RideAddressSearchSheet(
    viewModel: DriveViewModel,
    activeField: String,
    onFieldChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirmRoute: () -> Unit,
    onAskToPay: () -> Unit,
    savedPlaces: List<Destination>
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val suggestions = viewModel.suggestions.value

    val pickupAddr = viewModel.pickupAddress.value.ifBlank { "Current location" }
    val selectedDest = viewModel.selectedDestination.value
    val destAddr = selectedDest?.name ?: ""
    val stops = viewModel.tripStops

    val homePlace = savedPlaces.find { it.type == DestinationType.HOME }
    val workPlace = savedPlaces.find { it.type == DestinationType.WORK }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Plan your route", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Clear, contentDescription = "Close")
            }
        }

        Spacer(Modifier.height(12.dp))

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Pickup Input Row
                RideStopRow(
                    label = "Pickup",
                    value = pickupAddr,
                    dot = ElectricBlue,
                    onClick = {
                        onFieldChange("pickup")
                        query = ""
                    }
                )

                // Intermediate Stops
                stops.forEachIndexed { index, stop ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            RideStopRow(
                                label = "Stop ${index + 1}",
                                value = stop.name.ifBlank { stop.address },
                                dot = MaterialTheme.colorScheme.tertiary,
                                onClick = {
                                    onFieldChange("stop_$index")
                                    query = ""
                                }
                            )
                        }
                        Text(
                            "Remove",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { viewModel.removeTripStop(index) }
                        )
                    }
                }

                // Destination Input Row
                RideStopRow(
                    label = "Destination",
                    value = destAddr.ifBlank { "Where to?" },
                    dot = MaterialTheme.colorScheme.error,
                    onClick = {
                        onFieldChange("dest")
                        query = ""
                    }
                )

                if (stops.size < 2) {
                    Text(
                        "+ Add stop",
                        color = ElectricBlue,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            onFieldChange("add_stop")
                            query = ""
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Search Input Field
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                viewModel.searchPlaces(context, it)
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    when {
                        activeField == "pickup" -> "Search pickup location..."
                        activeField.startsWith("stop") || activeField == "add_stop" -> "Search stop location..."
                        else -> "Search destination..."
                    }
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Clear, null)
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        // Suggestions or Shortcuts
        if (query.isNotBlank()) {
            LazyColumn(
                modifier = Modifier.height(220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestions, key = { it.id }) { place ->
                    Surface(
                        onClick = {
                            viewModel.getPlaceDetails(context, place) { detailed ->
                                when {
                                    activeField == "pickup" -> {
                                        viewModel.updatePickupLocation(
                                            LatLng(detailed.latitude, detailed.longitude),
                                            detailed.name.ifBlank { detailed.address }
                                        )
                                    }
                                    activeField == "add_stop" || activeField.startsWith("stop") -> {
                                        viewModel.addTripStop(detailed)
                                    }
                                    else -> {
                                        viewModel.updateSelectedDestination(detailed)
                                        viewModel.refreshQuotedRoute()
                                    }
                                }
                                query = ""
                            }
                        },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(place.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (place.address.isNotBlank()) {
                                Text(place.address, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        } else {
            // Saved Place Shortcuts & Ask to Pay
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RideShortcut(Icons.Default.Home, homePlace?.name ?: "Home", Modifier.weight(1f)) {
                    if (homePlace != null) {
                        viewModel.updateSelectedDestination(homePlace)
                        viewModel.refreshQuotedRoute()
                        onConfirmRoute()
                    } else {
                        onFieldChange("dest")
                    }
                }
                RideShortcut(Icons.Default.Work, workPlace?.name ?: "Work", Modifier.weight(1f)) {
                    if (workPlace != null) {
                        viewModel.updateSelectedDestination(workPlace)
                        viewModel.refreshQuotedRoute()
                        onConfirmRoute()
                    } else {
                        onFieldChange("dest")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAskToPay() }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Menu, null, tint = ElectricBlue)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Ask someone to pay", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Send ride request to a contact", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Confirm Route Action Button
        Button(
            onClick = onConfirmRoute,
            enabled = selectedDest != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
        ) {
            Text("Confirm Route", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun AreaCountFloatingBanner(area: com.tpsk.tj.drive.model.AreaPresence?, error: String?) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (area != null) Color(0xFF4CAF50) else Color.Gray)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = when {
                        area != null -> "${area.drivers} drivers around you within ${area.radius_km.toInt()} km"
                        error != null -> "Couldn't check drivers nearby"
                        else -> "Checking drivers around you"
                    },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Text(
                    text = "Online drivers in this area. Names and pins stay hidden.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun RideStopRow(label: String, value: String, dot: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text(value, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
        }
    }
}

@Composable
private fun RideShortcut(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        }
    }
}

@Composable
private fun RideRequestingCard(
    pickup: String,
    destination: String,
    ride: RideOption?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Finding your TJ driver...", fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = ElectricBlue)
                    Spacer(Modifier.height(14.dp))
                    Text("Request sent", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Finding a free driver...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "You will see it here as soon as a driver accepts.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RideStopRow("Pickup", pickup.ifBlank { "Current location" }, ElectricBlue) {}
                    RideStopRow("Destination", destination, MaterialTheme.colorScheme.error) {}
                }
            }
            if (ride != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DirectionsCar, null, tint = ElectricBlue)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("${ride.name} · R ${ride.price}", fontWeight = FontWeight.SemiBold)
                            Text("Wallet", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
            Button(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("CANCEL REQUEST", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RideActiveCard(
    viewModel: DriveViewModel,
    chatViewModel: com.tpsk.tj.chat.ui.viewmodel.ChatViewModel,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val driver = viewModel.assignedDriver.value
    val status = viewModel.bookingStatus.value
    val eta = viewModel.remainingTime.value
    var nowSeconds by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }

    LaunchedEffect(status) {
        while (true) {
            nowSeconds = System.currentTimeMillis() / 1000
            delay(1000)
        }
    }

    val title = when (status) {
        BookingStatus.ARRIVED -> "Driver has arrived"
        BookingStatus.IN_PROGRESS -> "Your driver is completing this ride"
        else -> if (eta.isNullOrBlank()) "Driver accepted. They are on the way" else "Driver accepted · arriving in $eta"
    }

    val subtitle = when (status) {
        BookingStatus.ARRIVED -> "Meet your driver and give them the PIN to start. ${waitCopy(viewModel.arrivedAt.value, nowSeconds)}"
        BookingStatus.IN_PROGRESS -> "The trip has started. You will see it here until the driver finishes."
        else -> "The driver accepted your request and is coming to the pickup."
    }

    val progress = when (status) {
        BookingStatus.ARRIVED -> 0.7f
        BookingStatus.IN_PROGRESS -> 0.9f
        else -> 0.4f
    }

    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = ElectricBlue)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

            viewModel.activeStops.value.forEach { stop ->
                val state = when {
                    stop.left_at > 0L -> "done"
                    stop.arrived_at > 0L -> "waiting, R2 per minute after 3 free minutes"
                    else -> "coming up"
                }
                Text("${stop.address.ifBlank { "Stop ${stop.index + 1}" }} · $state", fontSize = 12.sp)
            }

            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = ElectricBlue,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(ElectricBlue.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(driver?.name?.take(1)?.uppercase() ?: "D", fontWeight = FontWeight.Bold, color = ElectricBlue)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(driver?.name ?: "Your driver", fontWeight = FontWeight.Bold)
                            if (driver != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
                                    Text(" ${"%.1f".format(driver.rating)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(driver?.vehicleModel ?: "Vehicle", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(driver?.licensePlate ?: "", fontWeight = FontWeight.Bold, color = ElectricBlue)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val id = driver?.id?.replace("driver_", "") ?: return@Button
                                chatViewModel.startVoiceOrVideoCall(
                                    receiverId = id,
                                    callType = com.tpsk.tj.chat.data.CallType.VOICE,
                                    name = driver.name
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)
                        ) {
                            Icon(Icons.Default.Call, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call")
                        }
                        Button(
                            onClick = {
                                val id = driver?.id?.replace("driver_", "") ?: return@Button
                                scope.launch {
                                    chatViewModel.initiateDM(id).collect { res ->
                                        if (res is com.tpsk.tj.common.util.Resource.Success && !res.data.isNullOrBlank()) {
                                            Toast.makeText(context, "Chat opened", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface)
                        ) {
                            Icon(Icons.Default.Chat, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Message")
                        }
                    }
                }
            }

            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Trip details", fontWeight = FontWeight.Bold)
                    RideStopRow("Pickup", viewModel.pickupAddress.value.ifBlank { "Pickup" }, ElectricBlue) {}
                    RideStopRow("Dropoff", viewModel.selectedDestination.value?.name ?: "Destination", MaterialTheme.colorScheme.error) {}
                    Text(
                        "Fare  R ${"%.2f".format(viewModel.selectedRide.value?.price?.toDoubleOrNull() ?: 0.0)} (Wallet)",
                        fontWeight = FontWeight.SemiBold
                    )
                    viewModel.safetyPin.value?.let { pin ->
                        Text("Your PIN is $pin. Give it to the driver to start.", color = ElectricBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (status != BookingStatus.IN_PROGRESS) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Warning, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("EMERGENCY", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("CANCEL RIDE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun waitCopy(arrivedAt: Long, nowSeconds: Long): String {
    if (arrivedAt <= 0L) return "3 minutes are free, then waiting is R2 per minute."
    val left = 180 - (nowSeconds - arrivedAt)
    return if (left > 0) "Free waiting: ${left / 60}m ${left % 60}s left" else "Waiting fee is running at R2 per minute"
}
