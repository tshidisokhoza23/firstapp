package com.tpsk.tj.chat.broadcasts.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class BroadcastItem(
    val id: String,
    val orgName: String,
    val isVerified: Boolean = true,
    val subtext: String,
    val isPromoted: Boolean = false,
    val title: String,
    val body: String,
    val locationText: String,
    val validUntilText: String,
    val buttonText: String,
    val buttonIconType: String = "campaign", // "campaign" or "view"
    val orgLogoColor: Color,
    val bannerGradient: List<Color>,
    val bannerTitleText: String = "",
    val bannerSubText: String = ""
)

@Composable
fun BroadcastsTabScreen(
    bottomPadding: Dp = 0.dp,
    onBroadcastClick: (BroadcastItem) -> Unit = {}
) {
    val dummyBroadcasts = listOf(
        BroadcastItem(
            id = "1",
            orgName = "Gauteng Provincial Government",
            isVerified = true,
            subtext = "Gauteng • 2 hours ago",
            isPromoted = true,
            title = "Important Service Delivery Update",
            body = "Get the latest information on services, programmes and support in Gauteng.",
            locationText = "Gauteng Province",
            validUntilText = "Valid until 30 Nov 2026",
            buttonText = "Learn More",
            buttonIconType = "campaign",
            orgLogoColor = Color(0xFF1E3A8A),
            bannerGradient = listOf(Color(0xFF1D4ED8), Color(0xFF0284C7)),
            bannerTitleText = "STAY\nINFORMED",
            bannerSubText = "GAUTENG"
        ),
        BroadcastItem(
            id = "2",
            orgName = "SABC",
            isVerified = true,
            subtext = "1 day ago",
            isPromoted = true,
            title = "Digital TV Switch-Off",
            body = "Make sure you're ready before 31 Dec 2026. Stay connected to your favourite channels.",
            locationText = "South Africa",
            validUntilText = "Valid until 31 Dec 2026",
            buttonText = "Read More",
            buttonIconType = "campaign",
            orgLogoColor = Color(0xFF111827),
            bannerGradient = listOf(Color(0xFF111827), Color(0xFF1F2937)),
            bannerTitleText = "SABC",
            bannerSubText = "Mzansi fo sho"
        ),
        BroadcastItem(
            id = "3",
            orgName = "Standard Bank",
            isVerified = true,
            subtext = "1 day ago",
            isPromoted = true,
            title = "Explore New Banking Solutions",
            body = "Discover innovative banking solutions for you, your family and your business.",
            locationText = "South Africa",
            validUntilText = "Valid until 31 Dec 2026",
            buttonText = "Learn More",
            buttonIconType = "campaign",
            orgLogoColor = Color(0xFF0284C7),
            bannerGradient = listOf(Color(0xFF0369A1), Color(0xFF0284C7)),
            bannerTitleText = "Standard Bank",
            bannerSubText = "IT CAN BE."
        ),
        BroadcastItem(
            id = "4",
            orgName = "City of Ekurhuleni",
            isVerified = true,
            subtext = "City of Ekurhuleni • 2 days ago",
            isPromoted = false,
            title = "Service Delivery Update",
            body = "Water supply maintenance in your area. Areas affected: Tembisa, Kempton Park.",
            locationText = "Ekurhuleni",
            validUntilText = "Valid until 28 Nov 2026",
            buttonText = "View Details",
            buttonIconType = "view",
            orgLogoColor = Color(0xFF047857),
            bannerGradient = listOf(Color(0xFF065F46), Color(0xFF047857)),
            bannerTitleText = "CITY OF\nEKURHULENI",
            bannerSubText = "WATER UPDATE"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = bottomPadding + 96.dp)
    ) {
        // Header Section (Circular Megaphone Badge + Title + Subtitle)
        item(key = "header_announcements") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp, start = 16.dp, end = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF7C3AED), Color(0xFF06B6D4))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = "Announcements",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Announcements",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Important messages from organisations across South Africa.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Broadcast Feed Cards List (Compact vertical spacing directly underneath)
        items(dummyBroadcasts, key = { it.id }) { broadcast ->
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                BroadcastCard(broadcast = broadcast, onClick = { onBroadcastClick(broadcast) })
            }
        }
    }
}

@Composable
fun BroadcastCard(
    broadcast: BroadcastItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Organization Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Org Logo
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(broadcast.orgLogoColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = broadcast.orgName.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Org Name + Verified Badge + Subtext
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = broadcast.orgName,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (broadcast.isVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Verified",
                                tint = Color(0xFF00B4D8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = broadcast.subtext,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Promoted Pill Badge + Menu Icon
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (broadcast.isPromoted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF8E2DE2).copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "Promoted",
                                color = Color(0xFFC084FC),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Body Row: Left Banner Image + Right Headline, Description, Location, Expiry
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Left Square Banner Artwork
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(broadcast.bannerGradient))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = broadcast.bannerTitleText,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (broadcast.bannerSubText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = broadcast.bannerSubText,
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 8.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Right Column (Headline, Description, Location, Date)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = broadcast.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = broadcast.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Location Pin + Validity Date
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = broadcast.locationText,
                            color = Color.Gray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = broadcast.validUntilText,
                            color = Color.Gray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Full-Width Action Button at Bottom
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clickable { onClick() },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (broadcast.buttonIconType == "view") {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = broadcast.buttonText,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
