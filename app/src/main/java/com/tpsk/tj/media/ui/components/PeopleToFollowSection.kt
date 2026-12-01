package com.tpsk.tj.media.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tpsk.tj.media.model.SuggestedUserUiModel

@Composable
fun PeopleToFollowSection(
    suggestions: List<SuggestedUserUiModel>,
    onCardClick: (String) -> Unit,
    onFollowClick: (SuggestedUserUiModel) -> Unit,
    onDismissClick: (String) -> Unit,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        // Section Header Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "People you may know",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Discover interesting people on TJ.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(
                onClick = onSeeAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "See all",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue
                )
            }
        }

        // Horizontal Carousel (LazyRow)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = suggestions,
                key = { it.userId }
            ) { user ->
                SuggestedUserCard(
                    user = user,
                    onCardClick = { onCardClick(user.userId) },
                    onFollowClick = { onFollowClick(user) },
                    onDismissClick = { onDismissClick(user.userId) }
                )
            }
        }
    }
}
