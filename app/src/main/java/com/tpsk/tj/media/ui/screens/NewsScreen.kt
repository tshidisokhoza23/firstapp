package com.tpsk.tj.media.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.tpsk.tj.common.data.ads.AdUnitConfig
import com.tpsk.tj.home.ui.components.AppLogo
import com.tpsk.tj.home.ui.components.MoreShortcutsSheet
import com.tpsk.tj.media.ui.viewmodel.NewsViewModel
import com.tpsk.tj.media.util.NewsCustomTabsHelper

data class NewsArticle(
    val id: String,
    val title: String,
    val sourceName: String,
    val timeAgo: String,
    val imageUrl: String,
    val category: String,
    val summary: String = "",
    val originalUrl: String = "https://www.news24.com",
    val commentCount: Int = 0,
    var likeCount: Int = 0,
    var isLiked: Boolean = false
)

sealed interface NewsFeedItem {
    data class ArticleItem(val article: NewsArticle) : NewsFeedItem
    data class AdSlotItem(val slotIndex: Int) : NewsFeedItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
    onBack: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    onArticleClick: (NewsArticle) -> Unit = {},
    onCommentsClick: (NewsArticle) -> Unit = {},
    onShareToChat: (NewsArticle) -> Unit = {},
    newsViewModel: NewsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val feedItems by newsViewModel.feedItems.collectAsState()
    val isLoading by newsViewModel.isLoading.collectAsState()
    val isPaginationLoading by newsViewModel.isPaginationLoading.collectAsState()

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showTopMoreSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val filteredFeedItems by remember(feedItems, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                feedItems
            } else {
                feedItems.filter { item ->
                    when (item) {
                        is NewsFeedItem.ArticleItem -> {
                            item.article.title.contains(searchQuery, ignoreCase = true) ||
                            item.article.summary.contains(searchQuery, ignoreCase = true) ||
                            item.article.sourceName.contains(searchQuery, ignoreCase = true)
                        }
                        is NewsFeedItem.AdSlotItem -> true
                    }
                }
            }
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf false
            lastVisibleItem.index >= filteredFeedItems.size - 4
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            newsViewModel.loadMoreNews()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                Box(modifier = Modifier.background(Color.Transparent).statusBarsPadding()) {
                    if (isSearchActive) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            color = MaterialTheme.colorScheme.background,
                            tonalElevation = 4.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Search news...", color = Color.Gray) },
                                    leadingIcon = {
                                        IconButton(onClick = {
                                            isSearchActive = false
                                            searchQuery = ""
                                        }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear",
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        cursorColor = MaterialTheme.colorScheme.primary,
                                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                                    )
                                )
                            }
                        }
                    } else {
                        CenterAlignedTopAppBar(
                            title = {
                                AppLogo(size = 36.dp)
                            },
                            navigationIcon = {
                                IconButton(onClick = {
                                    if (onMenuClick != null) {
                                        onMenuClick()
                                    } else {
                                        showTopMoreSheet = true
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Menu",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { isSearchActive = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = Color.Transparent
                            )
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (isLoading && feedItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF00B4D8))
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(filteredFeedItems, key = { index, item ->
                            when (item) {
                                is NewsFeedItem.ArticleItem -> "article_${item.article.id}"
                                is NewsFeedItem.AdSlotItem -> "news_ad_${item.slotIndex}"
                            }
                        }) { _, item ->
                            when (item) {
                                is NewsFeedItem.ArticleItem -> {
                                    val article = item.article
                                    NewsCard(
                                        article = article,
                                        onArticleClick = {
                                            NewsCustomTabsHelper.launchNewsUrl(context, article.originalUrl) {
                                                onArticleClick(article)
                                            }
                                        },
                                        onCommentsClick = { onCommentsClick(article) },
                                        onLike = { newsViewModel.toggleLike(article.id) },
                                        onShareToChat = {
                                            onShareToChat(article)
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "${article.title}\n${article.sourceName} • ${article.timeAgo}\n${article.originalUrl}\nRead on TJ News!"
                                                )
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share to Chat"))
                                        }
                                    )
                                }
                                is NewsFeedItem.AdSlotItem -> {
                                    com.tpsk.tj.common.ui.components.FeedNativeAd(
                                        adUnitId = AdUnitConfig.NATIVE_POSTS_ID,
                                        slotKey = "news-ad-${item.slotIndex}",
                                        layoutResId = com.tpsk.tj.R.layout.native_ad_news,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (isPaginationLoading) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Color(0xFF00B4D8), modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showTopMoreSheet) {
            MoreShortcutsSheet(
                isVisible = true,
                onDismiss = { showTopMoreSheet = false },
                onNavigate = { route ->
                    showTopMoreSheet = false
                    // Handle navigation if needed
                }
            )
        }
    }
}

@Composable
fun NewsCard(
    article: NewsArticle,
    onArticleClick: () -> Unit = {},
    onCommentsClick: () -> Unit = {},
    onLike: () -> Unit = {},
    onShareToChat: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onArticleClick() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = article.imageUrl,
                contentDescription = article.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                contentScale = ContentScale.Crop
            )

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = article.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${article.sourceName} • ${article.timeAgo}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.clickable { onCommentsClick() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = "Comments",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${article.commentCount} Comments",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = onLike,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (article.isLiked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "Like",
                            tint = if (article.isLiked) Color(0xFF00B4D8) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = onShareToChat,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B4D8)),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Share to Chat",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
