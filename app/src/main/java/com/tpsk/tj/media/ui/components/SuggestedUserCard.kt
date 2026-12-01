package com.tpsk.tj.media.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tpsk.tj.media.model.SuggestedUserUiModel

val BrandBlue = Color(0xFF0077D6)

@Composable
fun SuggestedUserCard(
    user: SuggestedUserUiModel,
    onCardClick: () -> Unit,
    onFollowClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier
            .width(160.dp)
            .clickable(onClick = onCardClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Dismiss 'X' button in top-right with 48.dp touch target and 24.dp icon
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .clickable(onClick = onDismissClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss suggestion",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 10.dp)
            ) {
                // Profile Avatar (56.dp) with fallback
                var imageLoadError by remember(user.avatarUrl) { mutableStateOf(false) }

                if (!user.avatarUrl.isNullOrBlank() && !imageLoadError) {
                    AsyncImage(
                        model = com.tpsk.tj.common.util.MediaUtils.formatUrl(user.avatarUrl),
                        contentDescription = user.displayName,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        onError = { imageLoadError = true }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0284C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.displayName.take(1).uppercase().ifBlank { "U" },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Full Name
                Text(
                    text = user.displayName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(2.dp))

                // @username
                val formattedHandle = if (user.username.startsWith("@")) user.username else "@${user.username}"
                Text(
                    text = formattedHandle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Mutual Connection Line (Reserved consistent line height so cards stay exact same height)
                Text(
                    text = user.mutualConnectionsText.ifBlank { "Suggested for you" },
                    fontSize = 10.5.sp,
                    letterSpacing = (-0.2).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Full-width Pill Button at bottom
                Button(
                    onClick = onFollowClick,
                    enabled = !user.isFollowInFlight,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (user.isFollowed || user.isRequested) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            BrandBlue
                        },
                        contentColor = if (user.isFollowed || user.isRequested) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            Color.White
                        }
                    ),
                    border = if (user.isFollowed || user.isRequested) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    } else null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    if (user.isFollowInFlight) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = if (user.isFollowed) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = when {
                                user.isFollowed -> "Following"
                                user.isRequested -> "Requested"
                                else -> "Follow"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
