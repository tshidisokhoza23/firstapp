package com.tpsk.tj.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val index: Int
) {
    object Chat : BottomNavItem("chat_tab", "Chat", Icons.AutoMirrored.Filled.Chat, 0)
    object Social : BottomNavItem("social_tab", "Social", Icons.Default.Public, 1)
    object Nearby : BottomNavItem("nearby_tab", "Nearby", Icons.Default.LocationOn, 2)
    object News : BottomNavItem("news_tab", "News", Icons.Default.Newspaper, 3)
    object More : BottomNavItem("more_tab", "More", Icons.Default.MoreHoriz, 4)

    object Scroll : BottomNavItem("scroll_tab", "Scroll", Icons.Default.Videocam, 5)
    object Jobs : BottomNavItem("jobs_tab", "Job", Icons.Default.Work, 6)
    object Mingle : BottomNavItem("mingle_tab", "Friends", Icons.Outlined.AutoAwesome, 7)
    object Stream : BottomNavItem("stream_tab", "Stream", Icons.Default.MusicNote, 8)
    object Ride : BottomNavItem("ride_tab", "Rider", Icons.Default.DirectionsCar, 9)

    companion object {
        val items = java.util.Arrays.asList(Chat, Social, Nearby, News, More)
        val allItems = java.util.Arrays.asList(Chat, Social, Nearby, News, Scroll, Jobs, Mingle, Stream, Ride, More)
        
        fun fromIndex(index: Int): BottomNavItem {
            for (item in allItems) {
                if (item.index == index) return item
            }
            return Chat
        }
    }
}
