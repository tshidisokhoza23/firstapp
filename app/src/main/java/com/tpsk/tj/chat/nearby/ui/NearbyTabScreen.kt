@file:OptIn(ExperimentalMaterial3Api::class)

package com.tpsk.tj.chat.nearby.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.zIndex
import com.tpsk.tj.home.ui.components.AppLogo
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.tpsk.tj.chat.nearby.model.NearbyPost
import com.tpsk.tj.chat.nearby.model.NearbyReply
import com.tpsk.tj.chat.nearby.ui.viewmodel.NearbyViewModel
import com.tpsk.tj.common.ui.viewmodel.UserViewModel
import com.tpsk.tj.common.util.formatTwitterTime
import com.tpsk.tj.ui.navigation.Screen

@Composable
fun NearbyTabScreen(
    navController: NavController,
    bottomPadding: Dp = 0.dp,
    showCityPickerTrigger: Int = 0,
    nearbyViewModel: NearbyViewModel = hiltViewModel(),
    userViewModel: UserViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by nearbyViewModel.uiState.collectAsState()
    val currentUser by userViewModel.currentUser.collectAsState()

    var showRadiusPickerSheet by remember { mutableStateOf(false) }
    var showCityPickerSheet by remember { mutableStateOf(false) }
    var showNearbyDrawerSheet by remember { mutableStateOf(false) }
    var chatRequestPostTarget by remember { mutableStateOf<NearbyPost?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                nearbyViewModel.refreshLocationAndFeed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(8_000)
            nearbyViewModel.refreshLocationAndFeed()
        }
    }

    LaunchedEffect(showCityPickerTrigger) {
        if (showCityPickerTrigger > 0) {
            showCityPickerSheet = true
        }
    }

    val authorName = remember(currentUser) {
        currentUser?.displayName?.ifBlank { currentUser?.username }?.ifBlank { "You" } ?: "You"
    }
    val authorId = remember(currentUser) { currentUser?.id.orEmpty() }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { nearbyViewModel.refreshLocationAndFeed() }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (!message.isNullOrBlank()) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    androidx.activity.compose.BackHandler(enabled = isSearchActive || showNearbyDrawerSheet) {
        if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else {
            showNearbyDrawerSheet = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f),
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSearchActive) {
                            TextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search nearby posts, areas...", color = Color.Gray) },
                                modifier = Modifier.weight(1f),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    cursorColor = MaterialTheme.colorScheme.primary,
                                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                                ),
                                leadingIcon = {
                                    IconButton(onClick = { isSearchActive = false; searchQuery = "" }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true
                            )
                        } else {
                            IconButton(onClick = { showNearbyDrawerSheet = true }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu", tint = MaterialTheme.colorScheme.onSurface)
                            }

                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                AppLogo(size = 36.dp)
                            }

                            IconButton(onClick = { isSearchActive = true }) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp + bottomPadding, start = 12.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Item 1: Location Warning Banner if GPS is Off
                    if (!uiState.isGpsEnabled) {
                        item(key = "gps_warning_banner") {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.LocationOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Turn on device location to see live posts.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        }
                                    }) {
                                        Text("Turn On", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Item 2: Nearby Header Section
                    item(key = "nearby_header") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 6.dp)
                        ) {
                            // Centered circular location pin badge
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF7C3AED), Color(0xFF06B6D4))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Location Pin",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Nearby",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "Discover what's happening around you",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Location / Radius Chip Switcher (Interactive pill using theme surfaceVariant)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.clickable { showRadiusPickerSheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📍 ${if (uiState.coarseAreaName.isNotBlank() && uiState.coarseAreaName != "Nearby") uiState.coarseAreaName else "Ecaleni, Tembisa"} • Within ${uiState.radiusKm} km ⌄",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    val displayPosts = if (uiState.posts.isNotEmpty()) {
                        uiState.posts
                    } else if (uiState.hasLocationPermission) {
                        val currentArea = if (uiState.coarseAreaName.isNotBlank() && uiState.coarseAreaName != "Nearby") uiState.coarseAreaName else "Ecaleni, Tembisa"
                        listOf(
                            NearbyPost(
                                id = "seed_1",
                                userId = "user_tshidiso",
                                authorName = "Tshidiso Khoza",
                                coarseAreaName = currentArea,
                                content = "Does anyone know where I can find affordable building materials?",
                                distanceKm = 0.5,
                                replyCount = 12,
                                likeCount = 8,
                                createdAt = System.currentTimeMillis() - 7200000L,
                                imageUrls = emptyList()
                            ),
                            NearbyPost(
                                id = "seed_2",
                                userId = "user_tj_community",
                                authorName = "TJ Community",
                                coarseAreaName = "Tembisa",
                                content = "Local football tournament this Saturday at Tembisa Stadium. All teams welcome! ⚽",
                                distanceKm = 1.2,
                                replyCount = 5,
                                likeCount = 14,
                                createdAt = System.currentTimeMillis() - 10800000L,
                                imageUrls = listOf("https://images.unsplash.com/photo-1508098682722-e99c43a406b2")
                            ),
                            NearbyPost(
                                id = "seed_3",
                                userId = "user_nokuthula",
                                authorName = "Nokuthula Maseko",
                                coarseAreaName = currentArea,
                                content = "Where can I get affordable internet in Tembisa?",
                                distanceKm = 0.8,
                                replyCount = 18,
                                likeCount = 14,
                                createdAt = System.currentTimeMillis() - 14400000L,
                                imageUrls = emptyList()
                            )
                        )
                    } else {
                        emptyList()
                    }

                    val filteredPosts = if (isSearchActive && searchQuery.isNotBlank()) {
                        displayPosts.filter {
                            it.content.contains(searchQuery, ignoreCase = true) ||
                            it.authorName.contains(searchQuery, ignoreCase = true) ||
                            it.coarseAreaName.contains(searchQuery, ignoreCase = true)
                        }
                    } else {
                        displayPosts
                    }

                    if (filteredPosts.isEmpty()) {
                        item(key = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "Approximate Location Required",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Nearby needs approximate location to find posts around you.",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = {
                                                locationPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                                        Manifest.permission.ACCESS_FINE_LOCATION
                                                    )
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(20.dp)
                                        ) {
                                            Text("Allow Location")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                NearbyPostCard(
                                    post = post,
                                    currentUserAvatarUrl = currentUser?.avatarUrl,
                                    currentUserId = authorId,
                                    onAuthorClick = { },
                                    onMediaClick = { url ->
                                        navController.navigate(Screen.MediaViewer.createRoute(url, "image", 0L))
                                    },
                                    onLike = { nearbyViewModel.toggleLike(post.id) },
                                    onReply = {
                                        navController.navigate(
                                            Screen.DiscussionThread.createRoute(
                                                postId = post.id,
                                                postTitle = "${post.authorName}'s Public Thread",
                                                postSubtitle = "${post.coarseAreaName} • ${post.replyCount + 1} participants",
                                                authorName = post.authorName,
                                                authorDistance = "${post.distanceKm} km away",
                                                authorTime = formatTwitterTime(post.createdAt.toString()),
                                                postContent = post.content,
                                                authorId = post.userId
                                            )
                                        )
                                    },
                                    onRequestChat = {
                                        chatRequestPostTarget = post
                                    },
                                    onShare = {
                                        val sendIntent: Intent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, "${post.authorName} on Nearby (${post.coarseAreaName}): ${post.content}")
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share post"))
                                    },
                                    onReport = {
                                        nearbyViewModel.reportPost(post.id)
                                        Toast.makeText(context, "Post reported & hidden", Toast.LENGTH_SHORT).show()
                                    },
                                    onBlockUser = {
                                        nearbyViewModel.blockUser(post.userId)
                                        Toast.makeText(context, "User blocked", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }

                // Floating Action Button ("Post +")
                FloatingActionButton(
                    onClick = {
                        navController.navigate(Screen.CreateNearbyPost.createRoute(uiState.coarseAreaName))
                    },
                    containerColor = Color(0xFF1B3B36),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 20.dp + bottomPadding)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Post",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Post",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showNearbyDrawerSheet) {
        NearbyDrawerSheet(
            onDismiss = { showNearbyDrawerSheet = false },
            onNavigateMyPosts = {
                navController.navigate(Screen.MyNearbyPosts.route)
            },
            onNavigateChatRequests = {
                navController.navigate(Screen.ChatRequests.route)
            },
            onSelectLocation = {
                showCityPickerSheet = true
            },
            onNavigateSettings = {
                navController.navigate(Screen.Settings.route)
            }
        )
    }

    if (showRadiusPickerSheet) {
        AlertDialog(
            onDismissRequest = { showRadiusPickerSheet = false },
            title = { Text("Nearby range") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 25, 50).forEach { km ->
                        TextButton(
                            onClick = {
                                nearbyViewModel.setRadius(km)
                                showRadiusPickerSheet = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (uiState.radiusKm == km) "$km km (current)" else "$km km",
                                fontWeight = if (uiState.radiusKm == km) FontWeight.Bold else FontWeight.Normal,
                                color = Color(0xFF00B4D8)
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            showRadiusPickerSheet = false
                            showCityPickerSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Change area")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRadiusPickerSheet = false }) { Text("Close") }
            }
        )
    }

    if (showCityPickerSheet) {
        AreaPickerSheet(
            viewModel = nearbyViewModel,
            currentArea = uiState.selectedCity ?: uiState.coarseAreaName,
            onDismiss = { showCityPickerSheet = false },
            onAreaSelected = {
                showCityPickerSheet = false
            }
        )
    }

    chatRequestPostTarget?.let { post ->
        PrivateChatRequestSheet(
            post = post,
            onDismiss = { chatRequestPostTarget = null },
            onSendRequest = { inquiry ->
                nearbyViewModel.sendChatRequest(
                    post = post,
                    inquiryMessage = inquiry,
                    senderId = authorId,
                    senderName = authorName,
                    senderAvatarUrl = currentUser?.avatarUrl,
                    onSuccess = {
                        chatRequestPostTarget = null
                        Toast.makeText(context, "Chat request sent to ${post.authorName}!", Toast.LENGTH_LONG).show()
                    },
                    onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }
}

@Composable
fun NearbyDrawerSheet(
    onDismiss: () -> Unit,
    onNavigateMyPosts: () -> Unit,
    onNavigateChatRequests: () -> Unit,
    onSelectLocation: () -> Unit,
    onNavigateSettings: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Nearby Options",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            ListItem(
                headlineContent = { Text("My Posts", fontWeight = FontWeight.SemiBold) },
                leadingContent = { Icon(Icons.Default.EditNote, contentDescription = null, tint = Color(0xFF00B4D8)) },
                modifier = Modifier.clickable {
                    onDismiss()
                    onNavigateMyPosts()
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text("Message Requests", fontWeight = FontWeight.SemiBold) },
                leadingContent = { Icon(Icons.Default.MarkEmailUnread, contentDescription = null, tint = Color(0xFF00B4D8)) },
                modifier = Modifier.clickable {
                    onDismiss()
                    onNavigateChatRequests()
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text("Switch Location / Area", fontWeight = FontWeight.SemiBold) },
                leadingContent = { Icon(Icons.Default.Place, contentDescription = null, tint = Color(0xFF00B4D8)) },
                modifier = Modifier.clickable {
                    onDismiss()
                    onSelectLocation()
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )

            ListItem(
                headlineContent = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                leadingContent = { Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) },
                modifier = Modifier.clickable {
                    onDismiss()
                    onNavigateSettings()
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
    }
}

@Composable
fun PrivateChatRequestSheet(
    post: NearbyPost,
    onDismiss: () -> Unit,
    onSendRequest: (inquiryMessage: String) -> Unit
) {
    var message by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF00B4D8)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!post.authorAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = post.authorAvatarUrl,
                            contentDescription = post.authorName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = post.authorName.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "Message ${post.authorName} Privately",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Send a private inquiry request without spamming inbox",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "REGARDING POST",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00B4D8)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = post.content,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = message,
                onValueChange = { if (it.length <= 250) message = it },
                placeholder = { Text("Write your private inquiry message...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (message.trim().isNotBlank()) {
                        onSendRequest(message.trim())
                    }
                },
                enabled = message.trim().isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B4D8))
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send Private Request", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun NearbyPostCard(
    post: NearbyPost,
    currentUserAvatarUrl: String?,
    currentUserId: String,
    onAuthorClick: () -> Unit = {},
    onMediaClick: (String) -> Unit = {},
    onLike: () -> Unit,
    onReply: () -> Unit,
    onRequestChat: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
    onBlockUser: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(false) }
    var isTextOverflowed by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onReply() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Top Header Row (Avatar on left, Author details in middle, More options menu on right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Left Column: Circular avatar pinned at top-left
                if (!post.authorAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = com.tpsk.tj.common.util.MediaUtils.formatUrl(post.authorAvatarUrl),
                        contentDescription = post.authorName,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAuthorClick),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (post.authorName.contains("TJ", ignoreCase = true)) Color(0xFF0284C7)
                                else post.authorAvatarColor
                            )
                            .clickable(onClick = onAuthorClick),
                        contentAlignment = Alignment.Center
                    ) {
                        if (post.authorName.contains("TJ", ignoreCase = true)) {
                            com.tpsk.tj.home.ui.components.AppLogo(size = 24.dp)
                        } else {
                            Text(
                                text = post.authorName.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Center Content Column: Header Line 1 & Line 2
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    // Header Line 1: Author Name + Relative Timestamp (• 2h ago)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = post.authorName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "• ${formatTwitterTime(post.createdAt.toString())}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    // Header Line 2: Location Pin + Area (📍 Ecaleni, Tembisa)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            tint = Color(0xFF00B4D8),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = post.coarseAreaName,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Three-dots Overflow Menu (⋮) on Top-Right
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More Options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (post.userId != currentUserId) {
                            DropdownMenuItem(
                                text = { Text("Message Privately") },
                                leadingIcon = { Icon(Icons.Default.Chat, contentDescription = null, tint = Color(0xFF00B4D8)) },
                                onClick = {
                                    showMenu = false
                                    onRequestChat()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Report Post") },
                            leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onReport()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Block User") },
                            leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onBlockUser()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Body Row: Full-width left alignment (flush with avatar's left edge), text on left with line clamping + See more/less toggle, paired with right-aligned landscape thumbnail
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = post.content,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 6,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { textLayoutResult ->
                            if (!isExpanded && textLayoutResult.hasVisualOverflow) {
                                isTextOverflowed = true
                            }
                        }
                    )

                    if (isTextOverflowed || isExpanded) {
                        Text(
                            text = if (isExpanded) "See less" else "See more",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00B4D8),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clickable { isExpanded = !isExpanded }
                        )
                    }
                }

                if (post.imageUrls.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .width(116.dp)
                            .height(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onMediaClick(post.imageUrls[0]) },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = com.tpsk.tj.common.util.MediaUtils.formatUrl(post.imageUrls[0]),
                            contentDescription = "Post photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer Action Row: Spans full inner width (Comment and Like flush left, Share pinned on far right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Comment Outline Icon + Count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onReply() }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ModeComment,
                        contentDescription = "Comments",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.replyCount}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(20.dp))

                // Thumbs-Up Outline Icon + Count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { onLike() }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (post.isLiked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "Likes",
                        tint = if (post.isLiked) Color(0xFF00B4D8) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${post.likeCount}",
                        fontSize = 12.sp,
                        color = if (post.isLiked) Color(0xFF00B4D8) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Right-aligned Share icon pinned to right edge
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NearbyPostImages(
    imageUrls: List<String>,
    onImageClick: (String) -> Unit = {}
) {
    if (imageUrls.isEmpty()) return
    val shape = RoundedCornerShape(12.dp)
    if (imageUrls.size == 1) {
        val url = com.tpsk.tj.common.util.MediaUtils.formatUrl(imageUrls[0]) ?: imageUrls[0]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .clickable { onImageClick(url) },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = url,
                contentDescription = "Post photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                contentScale = ContentScale.Crop
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            imageUrls.forEach { rawUrl ->
                val url = com.tpsk.tj.common.util.MediaUtils.formatUrl(rawUrl) ?: rawUrl
                Box(
                    modifier = Modifier
                        .height(260.dp)
                        .width(220.dp)
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .clickable { onImageClick(url) },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = url,
                        contentDescription = "Post photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}
