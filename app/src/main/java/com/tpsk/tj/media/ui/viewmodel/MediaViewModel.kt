package com.tpsk.tj.media.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.tpsk.tj.media.data.api.TrendingTopic
import com.tpsk.tj.media.data.realtime.PostSocketListener
import com.tpsk.tj.media.data.realtime.PostWebSocketClient
import com.tpsk.tj.media.model.*
import com.tpsk.tj.chat.model.Contact
import com.tpsk.tj.common.util.MediaUtils
import com.tpsk.tj.common.util.Resource
import com.tpsk.tj.media.domain.repository.SocialRepository
import com.tpsk.tj.account.domain.repository.AccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.util.HashMap
import java.util.ArrayList
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

import com.tpsk.tj.common.data.ads.AdUnitConfig
import com.tpsk.tj.common.data.ads.NativeAdPool

@HiltViewModel
class MediaViewModel @Inject constructor(
    private val socialRepository: SocialRepository,
    private val accountRepository: AccountRepository,
    private val adManager: com.tpsk.tj.common.data.ads.AdManager,
    private val postWebSocketClient: PostWebSocketClient,
    private val studioApi: com.tpsk.tj.common.data.api.StudioApi,
    private val contestRepository: com.tpsk.tj.media.data.repository.ContestRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MediaUiState())
    val uiState: StateFlow<MediaUiState> = _uiState.asStateFlow()

    private val _shortReplies = MutableStateFlow<Resource<List<Post>>>(Resource.Success(emptyList()))
    val shortReplies: StateFlow<Resource<List<Post>>> = _shortReplies.asStateFlow()
    private var shortRepliesPostId: String? = null

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _searchResults = MutableStateFlow<Resource<List<Post>>>(Resource.Success(emptyList()))
    val searchResults: StateFlow<Resource<List<Post>>> = _searchResults.asStateFlow()

    private var currentSearchJob: kotlinx.coroutines.Job? = null
    private val searchCache = HashMap<String, Pair<List<Post>, Long>>()
    private val searchTtlMs = 120_000L

    private val _preloadedAds = MutableStateFlow<List<Any>>(emptyList())
    val preloadedAds: StateFlow<List<Any>> = _preloadedAds.asStateFlow()
    private val _preloadedShortAds = MutableStateFlow<List<Any>>(emptyList())
    val preloadedShortAds: StateFlow<List<Any>> = _preloadedShortAds.asStateFlow()

    private val _adsLoaded = MutableStateFlow(false)
    val adsLoaded: StateFlow<Boolean> = _adsLoaded.asStateFlow()

    private val _suggestedUserModels = MutableStateFlow<List<SuggestedUserUiModel>>(
        listOf(
            SuggestedUserUiModel(
                userId = "dummy_user_1",
                displayName = "Kagiso Molefe",
                username = "kagiso_m",
                avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150",
                mutualConnectionsText = "Followed by Sarah + 4 others",
                isFollowed = false
            ),
            SuggestedUserUiModel(
                userId = "dummy_user_2",
                displayName = "Thabo Ndlovu",
                username = "thabo_dev",
                avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150",
                mutualConnectionsText = "Followed by Sipho + 2 others",
                isFollowed = false
            ),
            SuggestedUserUiModel(
                userId = "dummy_user_3",
                displayName = "Zinhle Dlamini",
                username = "zinhle_art",
                avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150",
                mutualConnectionsText = "Suggested for you",
                isFollowed = false
            ),
            SuggestedUserUiModel(
                userId = "dummy_user_4",
                displayName = "Lethabo Nkosi",
                username = "lethabo_tech",
                avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150",
                mutualConnectionsText = "Followed by Lerato + 1 other",
                isFollowed = false
            ),
            SuggestedUserUiModel(
                userId = "dummy_user_5",
                displayName = "Nomvula Khumalo",
                username = "nomvula_k",
                avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=150",
                mutualConnectionsText = "Suggested for you",
                isFollowed = false
            )
        )
    )
    val suggestedUserModels: StateFlow<List<SuggestedUserUiModel>> = _suggestedUserModels.asStateFlow()

    private val inFlightUserIds = MutableStateFlow<Set<String>>(emptySet())
    private val dismissedUserIds = mutableSetOf<String>()

    private val _isGlobalPlaybackPaused = MutableStateFlow(false)
    val isGlobalPlaybackPaused: StateFlow<Boolean> = _isGlobalPlaybackPaused.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _unreadNotificationCount = MutableStateFlow(0)
    val unreadNotificationCount: StateFlow<Int> = _unreadNotificationCount.asStateFlow()
    private val posting = AtomicBoolean(false)

    fun fetchNotificationsCount() {
        viewModelScope.launch {
            var counted = false
            socialRepository.getUnreadNotificationCount().collect { res ->
                if (res is Resource.Success) {
                    _unreadNotificationCount.value = res.data ?: 0
                    counted = true
                }
            }
            if (counted) return@launch
            // Count route is not deployed yet. Fall back to unread rows only, and
            // never treat a failed fetch as zero.
            socialRepository.getSocialNotifications().collect { res ->
                if (res is Resource.Success) {
                    _unreadNotificationCount.value = res.data.orEmpty().count { !it.isRead && it.id.isNotBlank() }
                }
            }
        }
    }

    fun hidePost(postId: String) {
        if (postId.isBlank()) return
        viewModelScope.launch {
            socialRepository.hidePostLocally(postId)
        }
    }

    // Session-based unique view tracking to avoid redundant API calls
    private val viewedPostsThisSession = HashSet<String>()

    // Posts/shorts/stories broadcasts arrive over the dedicated /ws/posts socket
    // (PostWebSocketClient), not the chat socket. Declared before init{} below since
    // Kotlin runs property initializers/init blocks in textual order, and init{}
    // calls connectPostRealtime() which needs this already constructed.
    // Count updates are applied in-place by RealtimeEngagementManager; only
    // structural actions (new posts/shorts) should force a full feed refresh.
    private val feedRefreshListener = object : PostSocketListener {
        override fun onOpen() {}
        override fun onPostsEvent(action: String, postId: String?, likes: Long?, reposts: Long?, shares: Long?, views: Long?, replies: Long?) {
            patchSelectedPostCounts(postId, likes, reposts, shares, views, replies)
            if (action == "created") {
                _uiState.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
            }
        }
        override fun onShortsEvent(action: String, shortId: String?, likes: Long?, reposts: Long?, shares: Long?, views: Long?, replies: Long?) {
            patchSelectedPostCounts(shortId, likes, reposts, shares, views, replies)
            if (action == "created") {
                _uiState.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
            }
        }
        override fun onStoriesEvent(action: String, storyId: String?) {
            _uiState.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
        }
        override fun onError(error: String) {}
    }

    private fun patchSelectedPostCounts(
        postId: String?,
        likes: Long?,
        reposts: Long?,
        shares: Long?,
        views: Long?,
        replies: Long?
    ) {
        val selected = _uiState.value.selectedPost ?: return
        if (postId.isNullOrBlank() || selected.id != postId) return
        _uiState.update {
            it.copy(
                selectedPost = selected.copy(
                    likes = likes ?: selected.likes,
                    repostCount = reposts ?: selected.repostCount,
                    shares = shares ?: selected.shares,
                    views = views ?: selected.views,
                    repliesCount = replies ?: selected.repliesCount
                )
            )
        }
    }

    init {
        preloadAds()
        loadFeed("standard")
        viewModelScope.launch {
            contestRepository.list("", "new").onSuccess { rows ->
                com.tpsk.tj.media.ui.components.ContestTags.replace(rows.map { it.hashtag })
            }
        }
        connectPostRealtime()
        fetchSuggestedUsers()
        fetchNotificationsCount()
    }

    private fun preloadAds() {
        viewModelScope.launch {
            android.util.Log.d("MediaViewModel", "Starting native ad preload...")
            val context = try {
                com.tpsk.tj.common.util.ContextProvider.context
            } catch (e: Exception) {
                android.util.Log.e("MediaViewModel", "Context provider error: ${e.message}")
                null
            }
            if (context == null) {
                android.util.Log.w("MediaViewModel", "No context available for ad preloading")
                _adsLoaded.value = true
                return@launch
            }
            // Warm a small pool. Screens take an ad on the first frame or skip the
            // slot. Do not block the feed on fill — that inserts a row later.
            _adsLoaded.value = true
            NativeAdPool.warm(adManager, context, AdUnitConfig.NATIVE_SHORTS_ID, portrait = true, target = 2)
        }
    }

    private var currentFeedType: String? = null

    fun loadFeed(type: String, categoryId: String? = null, forceReload: Boolean = false, qualityMode: String? = null) {
        val currentCategory = _uiState.value.selectedCategoryId
        val quality = qualityMode ?: _uiState.value.qualityMode
        com.tpsk.tj.media.ui.components.ActiveQuality.mode = quality
        if (!forceReload && currentFeedType == type && currentCategory == categoryId && _uiState.value.qualityMode == quality && qualityMode == null) return
        currentFeedType = type

        _uiState.update { 
            it.copy(
                selectedCategoryId = categoryId,
                qualityMode = quality,
                posts = socialRepository.getPostsPaging(
                    following = (type == "following"),
                    authorId = "",
                    feedType = type,
                    categoryId = if (categoryId == "all") null else categoryId,
                    qualityMode = quality
                ).cachedIn(viewModelScope)
            )
        }
    }

    fun selectCategory(categoryId: String?) {
        loadFeed(currentFeedType ?: "standard", categoryId, qualityMode = _uiState.value.qualityMode)
    }

    fun selectQualityMode(mode: String) {
        loadFeed(currentFeedType ?: "standard", _uiState.value.selectedCategoryId, forceReload = true, qualityMode = mode)
    }

    private fun connectPostRealtime() {
        postWebSocketClient.connect(feedRefreshListener)
    }

    fun refreshAll() {
        _uiState.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
        fetchSuggestedUsers()
        fetchTrendingTopics()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun getUserPosts(userId: String, type: String = "standard"): Flow<PagingData<Post>> {
        val normalizedId = if (userId == "null") "" else userId
        return socialRepository.getPostsPaging(following = false, authorId = normalizedId, feedType = type).cachedIn(viewModelScope)
    }

    fun getSavedPostsPaging(): Flow<PagingData<Post>> {
        return socialRepository.getPostsPaging(following = false, authorId = "", feedType = "standard", categoryId = "saved").cachedIn(viewModelScope)
    }

    fun loadReputation(userId: String, onResult: (Int) -> Unit) {
        val id = userId.ifBlank { "me" }
        viewModelScope.launch {
            val score = runCatching { studioApi.reputation(id).body()?.score }.getOrNull() ?: 50
            onResult(score.coerceIn(0, 100))
        }
    }

    fun fetchTrendingTopics() {
        viewModelScope.launch {
            socialRepository.getTrendingTopics().collect { res ->
                if (res is Resource.Success) {
                    _uiState.update { it.copy(trendingTopics = res.data ?: emptyList()) }
                }
            }
        }
    }

    fun fetchSuggestedUsers() {
        viewModelScope.launch {
            socialRepository.getSuggestedUsers().collect { res ->
                val currentUserId = try {
                    com.tpsk.tj.common.util.ContextProvider.context.getSharedPreferences("session", android.content.Context.MODE_PRIVATE).getString("user_id", "")
                } catch(_: Exception) { "" }

                val rawList = if (res is Resource.Success && !res.data.isNullOrEmpty()) {
                    res.data!!
                } else {
                    emptyList()
                }

                _uiState.update { it.copy(suggestedUsers = rawList) }

                val mapped = rawList
                    .filter { contact ->
                        contact.id != currentUserId &&
                        !contact.isFollowing &&
                        !dismissedUserIds.contains(contact.id)
                    }
                    .distinctBy { it.id }
                    .map { contact ->
                        SuggestedUserUiModel(
                            userId = contact.id,
                            displayName = contact.displayName.ifBlank { contact.username },
                            username = contact.username,
                            avatarUrl = contact.avatarUrl,
                            mutualConnectionsText = if (!contact.bio.isNullOrBlank()) contact.bio else "Suggested for you",
                            isFollowed = contact.isFollowing,
                            isRequested = false,
                            isPrivate = false,
                            isFollowInFlight = inFlightUserIds.value.contains(contact.id)
                        )
                    }

                if (mapped.isNotEmpty()) {
                    _suggestedUserModels.value = mapped
                } else {
                    val dummyDefaults = listOf(
                        SuggestedUserUiModel(
                            userId = "dummy_user_1",
                            displayName = "Kagiso Molefe",
                            username = "kagiso_m",
                            avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150",
                            mutualConnectionsText = "Followed by Sarah + 4 others",
                            isFollowed = false
                        ),
                        SuggestedUserUiModel(
                            userId = "dummy_user_2",
                            displayName = "Thabo Ndlovu",
                            username = "thabo_dev",
                            avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150",
                            mutualConnectionsText = "Followed by Sipho + 2 others",
                            isFollowed = false
                        ),
                        SuggestedUserUiModel(
                            userId = "dummy_user_3",
                            displayName = "Zinhle Dlamini",
                            username = "zinhle_art",
                            avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150",
                            mutualConnectionsText = "Suggested for you",
                            isFollowed = false
                        ),
                        SuggestedUserUiModel(
                            userId = "dummy_user_4",
                            displayName = "Lethabo Nkosi",
                            username = "lethabo_tech",
                            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150",
                            mutualConnectionsText = "Followed by Lerato + 1 other",
                            isFollowed = false
                        ),
                        SuggestedUserUiModel(
                            userId = "dummy_user_5",
                            displayName = "Nomvula Khumalo",
                            username = "nomvula_k",
                            avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=150",
                            mutualConnectionsText = "Suggested for you",
                            isFollowed = false
                        )
                    )
                    _suggestedUserModels.value = dummyDefaults.filter { !dismissedUserIds.contains(it.userId) }
                }
            }
        }
    }

    fun followSuggestedUser(userId: String) {
        if (inFlightUserIds.value.contains(userId)) return // Debounce / In-flight guard

        val currentList = _suggestedUserModels.value
        val target = currentList.firstOrNull { it.userId == userId } ?: return
        val wasFollowed = target.isFollowed
        val wasRequested = target.isRequested

        // Optimistic UI Update
        inFlightUserIds.update { it + userId }
        _suggestedUserModels.update { list ->
            list.map { item ->
                if (item.userId == userId) {
                    if (item.isPrivate) {
                        item.copy(isRequested = true, isFollowInFlight = true)
                    } else {
                        item.copy(isFollowed = true, isFollowInFlight = true)
                    }
                } else item
            }
        }

        viewModelScope.launch {
            socialRepository.updateAuthorFollowStatusLocally(userId, true)
            socialRepository.followUser(userId).collect { resource ->
                inFlightUserIds.update { it - userId }
                if (resource is Resource.Success) {
                    _suggestedUserModels.update { list ->
                        list.map { item ->
                            if (item.userId == userId) {
                                item.copy(isFollowInFlight = false)
                            } else item
                        }
                    }
                    _toastMessage.value = "Followed user"
                } else if (resource is Resource.Error) {
                    // Rollback on Failure
                    socialRepository.updateAuthorFollowStatusLocally(userId, false)
                    _suggestedUserModels.update { list ->
                        list.map { item ->
                            if (item.userId == userId) {
                                item.copy(
                                    isFollowed = wasFollowed,
                                    isRequested = wasRequested,
                                    isFollowInFlight = false
                                )
                            } else item
                        }
                    }
                    _toastMessage.value = "Couldn't update follow status. Try again."
                }
            }
        }
    }

    fun unfollowSuggestedUser(userId: String) {
        if (inFlightUserIds.value.contains(userId)) return // Debounce guard

        val currentList = _suggestedUserModels.value
        val target = currentList.firstOrNull { it.userId == userId } ?: return
        val wasFollowed = target.isFollowed
        val wasRequested = target.isRequested

        // Optimistic UI Update
        inFlightUserIds.update { it + userId }
        _suggestedUserModels.update { list ->
            list.map { item ->
                if (item.userId == userId) {
                    item.copy(isFollowed = false, isRequested = false, isFollowInFlight = true)
                } else item
            }
        }

        viewModelScope.launch {
            socialRepository.updateAuthorFollowStatusLocally(userId, false)
            socialRepository.unfollowUser(userId).collect { resource ->
                inFlightUserIds.update { it - userId }
                if (resource is Resource.Success) {
                    _suggestedUserModels.update { list ->
                        list.map { item ->
                            if (item.userId == userId) {
                                item.copy(isFollowInFlight = false)
                            } else item
                        }
                    }
                    _toastMessage.value = "Unfollowed user"
                } else if (resource is Resource.Error) {
                    // Rollback on Failure
                    socialRepository.updateAuthorFollowStatusLocally(userId, true)
                    _suggestedUserModels.update { list ->
                        list.map { item ->
                            if (item.userId == userId) {
                                item.copy(
                                    isFollowed = wasFollowed,
                                    isRequested = wasRequested,
                                    isFollowInFlight = false
                                )
                            } else item
                        }
                    }
                    _toastMessage.value = "Couldn't update follow status. Try again."
                }
            }
        }
    }

    fun dismissSuggestedUser(userId: String) {
        // Immediately remove card locally
        dismissedUserIds.add(userId)
        _suggestedUserModels.update { list ->
            list.filterNot { it.userId == userId }
        }

        // Background API call
        viewModelScope.launch {
            socialRepository.dismissSuggestion(userId).collect { /* Silent background */ }
        }
    }

    fun search(query: String, isGlobal: Boolean = false) {
        currentSearchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = Resource.Success(emptyList())
            return
        }

        val cacheKey = "${query}_$isGlobal"
        val now = System.currentTimeMillis()
        val cached = searchCache.get(cacheKey)
        if (cached != null) {
            val ts = cached.second
            if ((now - ts) < searchTtlMs) {
                _searchResults.value = Resource.Success(cached.first)
                return
            }
        }

        currentSearchJob = viewModelScope.launch {
            _searchResults.value = Resource.Loading()
            socialRepository.searchPosts(query, isGlobal).collect { res ->
                _searchResults.value = res
                if (res is Resource.Success) {
                    searchCache.put(cacheKey, Pair(res.data ?: emptyList(), System.currentTimeMillis()))
                }
            }
        }
    }

    fun loadDraft(onResult: (com.tpsk.tj.common.data.api.ComposeDraftDto) -> Unit) {
        viewModelScope.launch {
            val draft = runCatching { studioApi.loadDraft().body() }.getOrNull()
            if (draft != null) onResult(draft)
        }
    }

    fun saveDraft(meta: com.tpsk.tj.common.data.api.ComposeMetaDto) {
        viewModelScope.launch {
            runCatching { studioApi.saveDraft(meta) }
        }
    }

    fun searchPeople(query: String, onResult: (List<com.tpsk.tj.common.data.api.PersonDto>) -> Unit) {
        viewModelScope.launch {
            val people = runCatching { studioApi.searchPeople(query).body()?.people.orEmpty() }.getOrDefault(emptyList())
            onResult(people)
        }
    }

    fun loadPostContext(postId: String, authorId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val contextCard = runCatching { studioApi.postContext(postId).body() }.getOrNull()
            val notes = contextCard?.notes ?: runCatching { studioApi.listNotes(postId).body()?.notes.orEmpty() }.getOrDefault(emptyList())
            val edits = runCatching { studioApi.editHistory(postId).body()?.edits.orEmpty() }.getOrDefault(emptyList())
            val score = runCatching { studioApi.reputation(authorId).body() }.getOrNull()
            val text = buildString {
                append(score?.note ?: "Reputation is calculated from real posts, replies, and followers.")
                if (score != null) append("\nScore ${score.score}: ${score.posts} posts, ${score.helpfulReplies} replies, ${score.followers} followers.")
                append("\n\nLinks in this post")
                val links = contextCard?.links.orEmpty()
                if (links.isEmpty()) append("\nNone.") else links.forEach { append("\n$it") }
                append("\n\nCommunity notes")
                if (notes.isEmpty()) append("\nNone yet.") else notes.forEach { append("\n${it.id} @${it.author}: ${it.body} (${it.helpfulCount} helpful)") }
                append("\n\nEdit history")
                if (edits.isEmpty()) append("\nNo edits.") else edits.forEach { append("\n${it.previousText}") }
            }
            onResult(text)
        }
    }

    fun addCommunityNote(postId: String, body: String) {
        viewModelScope.launch { runCatching { studioApi.addNote(postId, com.tpsk.tj.common.data.api.NoteRequest(body)) } }
    }

    fun voteNote(postId: String, noteId: String) {
        viewModelScope.launch {
            runCatching { studioApi.voteNote(postId, noteId, com.tpsk.tj.common.data.api.NoteVoteRequest(true)) }
        }
    }

    fun suggestReply(postId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val reply = runCatching { studioApi.smartReplies(postId).body()?.suggestions?.firstOrNull() }.getOrNull()
            if (!reply.isNullOrBlank()) onResult(reply)
        }
    }

    fun searchGifs(query: String, onResult: (List<com.tpsk.tj.common.data.api.GifDto>, String?) -> Unit) {
        viewModelScope.launch {
            val response = runCatching { studioApi.searchGifs(query) }.getOrNull()
            val message = response?.errorBody()?.string()?.let { raw ->
                Regex("\"error\"\\s*:\\s*\"([^\"]+)\"").find(raw)?.groupValues?.getOrNull(1)
            }
            onResult(response?.body()?.gifs.orEmpty(), if (response?.isSuccessful == true) null else message ?: "GIF search is unavailable")
        }
    }

    fun artistCaption(imageUrl: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            var hostedUrl = imageUrl
            if (!hostedUrl.startsWith("http://") && !hostedUrl.startsWith("https://")) {
                val uri = if (hostedUrl.startsWith("/")) {
                    android.net.Uri.fromFile(java.io.File(hostedUrl))
                } else {
                    android.net.Uri.parse(hostedUrl)
                }
                var uploaded: String? = null
                accountRepository.uploadUri(com.tpsk.tj.common.util.ContextProvider.context, uri, "posts").collect { res ->
                    if (res is Resource.Success) uploaded = res.data?.url
                    else if (res is Resource.Error) _toastMessage.value = res.message
                }
                if (uploaded.isNullOrBlank()) {
                    onResult("Could not upload the picture for a caption.")
                    return@launch
                }
                hostedUrl = uploaded!!
            }
            val response = runCatching {
                studioApi.artistHelper(
                    com.tpsk.tj.common.data.api.ArtistHelperRequest(
                        taskType = "caption_generator",
                        title = "Photo",
                        story = "Write a caption for this image.",
                        imageUrl = hostedUrl
                    )
                )
            }.getOrNull()
            onResult(response?.body()?.result?.ifBlank { null } ?: "AI caption is unavailable until the server has an AI key.")
        }
    }

    fun requestCommission(artistId: String, brief: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val response = runCatching {
                studioApi.createCommission(com.tpsk.tj.common.data.api.CommissionCreateRequest(artistId, brief))
            }.getOrNull()
            val message = response?.errorBody()?.string()?.let { raw ->
                Regex("\"error\"\\s*:\\s*\"([^\"]+)\"").find(raw)?.groupValues?.getOrNull(1)
            }
            onResult(if (response?.isSuccessful == true) "Commission request sent." else message ?: "Could not send commission request")
        }
    }

    fun exportPosts(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val posts = runCatching { studioApi.exportMine().body()?.posts.orEmpty() }.getOrDefault(emptyList())
            onResult(if (posts.isEmpty()) "No posts to export." else posts.joinToString("\n\n") { it.content })
        }
    }

    fun loadCircles(onResult: (List<com.tpsk.tj.common.data.api.CircleDto>) -> Unit) {
        viewModelScope.launch {
            val circles = runCatching { studioApi.listCircles().body()?.circles.orEmpty() }.getOrDefault(emptyList())
            onResult(circles)
        }
    }

    fun createPost(
        content: String, 
        mediaUris: List<String> = emptyList(), 
        postType: String = "standard", 
        mediaType: String? = null,
        tags: List<String> = emptyList(), 
        channelId: String? = null, 
        pollOptions: List<String>? = null, 
        location: String? = null,
        parentPostId: String? = null,
        rootPostId: String? = null,
        repostOfId: String? = null,
        compose: com.tpsk.tj.common.data.api.ComposeMetaDto? = null,
        contestEntry: Boolean = false,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        if (content.isBlank() && mediaUris.isEmpty() && (pollOptions == null || pollOptions.isEmpty()) && repostOfId == null) {
            onComplete?.invoke(false)
            return
        }
        if (!posting.compareAndSet(false, true)) {
            onComplete?.invoke(false)
            return
        }
        viewModelScope.launch {
            var posted = false
            try {
            _uiState.update { it.copy(isLoading = true) }
            val finalUrls = ArrayList<String>()
            var thumbnailUrl: String? = null
            
            val context = com.tpsk.tj.common.util.ContextProvider.context

            for (uriStr in mediaUris) {
                android.util.Log.d("MediaViewModel", "Processing media URI: $uriStr")
                val uri = if (uriStr.startsWith("/")) {
                     android.net.Uri.fromFile(java.io.File(uriStr))
                } else {
                     android.net.Uri.parse(uriStr)
                }

                val isVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true ||
                    MediaUtils.isVideo(uriStr)
                val isAudio = !isVideo && isMediaAudio(uriStr)

                // Generate a thumbnail for the first selected video.
                if (thumbnailUrl == null && isVideo) {
                    val thumbFile = MediaUtils.getVideoThumbnail(context, uri)
                    if (thumbFile != null) {
                        accountRepository.uploadFile(thumbFile, "thumbnails").collect { res ->
                            if (res is Resource.Success && res.data != null) {
                                thumbnailUrl = res.data.url
                                thumbFile.delete()
                            }
                        }
                    }
                }

                if (uriStr.startsWith("content://") || uriStr.startsWith("file://") || uriStr.startsWith("/")) {
                    try {
                        if (uri != null) {
                            var uploadSuccess = false
                            val strippedImage = if (!isVideo && !isAudio) {
                                runCatching {
                                    com.tpsk.tj.media.util.MediaProcessor.processAndStripExif(context, uri)
                                }.getOrNull()
                            } else null
                            val uploadFlow = if (strippedImage != null) {
                                accountRepository.uploadFile(strippedImage, "posts")
                            } else {
                                accountRepository.uploadUri(context, uri, "posts")
                            }
                            uploadFlow.collect { res ->
                                if (res is Resource.Success && res.data != null) {
                                    finalUrls.add(res.data.url)
                                    uploadSuccess = true
                                } else if (res is Resource.Error) {
                                    _toastMessage.value = "Upload failed: ${res.message}"
                                }
                            }
                            strippedImage?.delete()
                            if (!uploadSuccess) {
                                _uiState.update { it.copy(isLoading = false) }
                                return@launch
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MediaViewModel", "File error: ${e.message}")
                        _toastMessage.value = "Could not read media: ${e.message ?: "file error"}"
                        return@launch
                    }
                } else {
                    finalUrls.add(uriStr)
                }
            }

            val videoCount = mediaUris.count { isMediaVideo(context, it, "") }
            val audioCount = mediaUris.count { !isMediaVideo(context, it, "") && isMediaAudio(it) }
            val imageCount = (mediaUris.size - videoCount - audioCount).coerceAtLeast(0)
            val kindCount = listOf(videoCount, audioCount, imageCount).count { it > 0 }
            val finalMediaType = when {
                postType == "short" -> "VIDEO"
                kindCount > 1 -> "MIXED"
                videoCount > 0 -> "VIDEO"
                audioCount > 0 -> "AUDIO"
                imageCount > 0 -> "IMAGE"
                else -> mediaType ?: "TEXT"
            }

            if (finalUrls.size == 0 && content.length == 0 && (pollOptions == null || pollOptions.size == 0) && repostOfId == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }

            socialRepository.createPost(content.trim(), finalUrls, postType, tags, channelId, pollOptions, location, finalMediaType, parentPostId, rootPostId, repostOfId = repostOfId, thumbnailUrl = thumbnailUrl, compose = compose, contestEntry = contestEntry).collect { res ->
                if (res is Resource.Success) {
                    posted = true
                    _toastMessage.value = if (parentPostId != null) "Reply posted" else "Post created successfully"
                    _uiState.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }

                    // ONLY reload main feed if creating a top-level post/short, NOT when commenting/replying!
                    if (postType != "reply" && parentPostId == null && rootPostId == null) {
                        loadFeed(type = postType, forceReload = true)
                    }

                    // REQUIREMENT: Refresh thread/replies immediately after replying
                    if (parentPostId != null || rootPostId != null) {
                        val countTargets = listOfNotNull(parentPostId, rootPostId).distinct()
                        countTargets.forEach { countTarget ->
                            socialRepository.incrementPostRepliesLocally(countTarget)
                        }
                        val selected = _uiState.value.selectedPost
                        if (selected != null && selected.id in countTargets) {
                            _uiState.update { it.copy(selectedPost = selected.copy(repliesCount = selected.repliesCount + 1)) }
                        }
                        countTargets.forEach { fetchShortReplies(it) }
                        val currentSelectedId = _uiState.value.selectedPost?.id
                        if (currentSelectedId != null) {
                            fetchReplies(currentSelectedId)
                        }
                    }
                } else if (res is Resource.Error) {
                    _toastMessage.value = "Failed to post: ${res.message}"
                }
            }
            } finally {
                posting.set(false)
                _uiState.update { it.copy(isLoading = false) }
                onComplete?.invoke(posted)
            }
        }
    }

    fun clearToast() { _toastMessage.value = null }

    private fun isMediaAudio(url: String?): Boolean {
        val s = url?.lowercase() ?: return false
        return s.endsWith(".m4a") || s.endsWith(".mp3") || s.endsWith(".aac") ||
            s.endsWith(".wav") || s.endsWith(".ogg") || s.contains("audio")
    }

    private fun isMediaVideo(context: android.content.Context, sourceUri: String?, uploadedUrl: String): Boolean {
        val uri = sourceUri?.let { android.net.Uri.parse(it) }
        return (uri != null && context.contentResolver.getType(uri)?.startsWith("video/") == true) ||
            MediaUtils.isVideo(sourceUri) ||
            MediaUtils.isVideo(uploadedUrl)
    }

    fun trackEngagement(
        postId: String, 
        eventType: String, 
        category: String,
        watchTimeMs: Int? = null,
        completed: Boolean? = null
    ) {
        viewModelScope.launch {
            socialRepository.trackEngagement(postId, eventType, category, watchTimeMs, completed).collect { }
        }
    }

    fun likePost(postId: String, currentLikes: Long, isLiked: Boolean) {
        viewModelScope.launch {
            val nextLiked = !isLiked
            val nextLikesCount = if (nextLiked) currentLikes + 1 else if (currentLikes > 0) currentLikes - 1 else 0L
            
            socialRepository.updatePostLikeLocally(postId, nextLikesCount, nextLiked)
            
            val selected = _uiState.value.selectedPost
            if (selected != null && selected.id == postId) {
                _uiState.update { it.copy(selectedPost = selected.copy(isLiked = nextLiked, likes = nextLikesCount)) }
            }

            if (nextLiked) {
                trackEngagement(postId, "like", "entertainment")
            }

            socialRepository.likePost(postId).collect { resource ->
                if (resource is Resource.Error) {
                    socialRepository.updatePostLikeLocally(postId, currentLikes, isLiked)
                    if (selected != null && selected.id == postId) {
                        _uiState.update { it.copy(selectedPost = selected) }
                    }
                    _toastMessage.value = "Failed to like post: ${resource.message}"
                }
            }
        }
    }

    fun repostPost(postId: String, currentReposts: Long, isReposted: Boolean) {
        viewModelScope.launch {
            val nextReposted = !isReposted
            val nextRepostsCount = if (nextReposted) currentReposts + 1 else if (currentReposts > 0) currentReposts - 1 else 0L
            
            socialRepository.updatePostRepostLocally(postId, nextRepostsCount, nextReposted)
            
            val selected = _uiState.value.selectedPost
            if (selected != null && selected.id == postId) {
                _uiState.update { it.copy(selectedPost = selected.copy(isReposted = nextReposted, repostCount = nextRepostsCount)) }
            }

            socialRepository.repostPost(postId).collect { resource ->
                if (resource is Resource.Error) {
                    socialRepository.updatePostRepostLocally(postId, currentReposts, isReposted)
                    if (selected != null && selected.id == postId) {
                        _uiState.update { it.copy(selectedPost = selected) }
                    }
                    _toastMessage.value = "Failed to repost: ${resource.message}"
                } else if (resource is Resource.Success) {
                    _toastMessage.value = if (nextReposted) "Reposted successfully" else "Repost removed"
                    if (nextReposted) trackEngagement(postId, "share", "entertainment")
                }
            }
        }
    }

    fun sharePost(postId: String, currentShares: Long) {
        viewModelScope.launch {
            val nextSharesCount = currentShares + 1
            
            socialRepository.updatePostShareLocally(postId, nextSharesCount)
            
            val selected = _uiState.value.selectedPost
            if (selected != null && selected.id == postId) {
                _uiState.update { it.copy(selectedPost = selected.copy(shares = nextSharesCount)) }
            }

            socialRepository.sharePost(postId).collect { resource ->
                if (resource is Resource.Error) {
                    socialRepository.updatePostShareLocally(postId, currentShares)
                    if (selected != null && selected.id == postId) {
                        _uiState.update { it.copy(selectedPost = selected) }
                    }
                } else if (resource is Resource.Success) {
                    trackEngagement(postId, "share", "entertainment")
                }
            }
        }
    }

    fun viewPost(postId: String) {
        if (viewedPostsThisSession.contains(postId)) return
        viewedPostsThisSession.add(postId)
        
        viewModelScope.launch {
            socialRepository.viewPost(postId).collect { }
            trackEngagement(postId, "view", "entertainment")
        }
    }

    fun bookmarkPost(postId: String) {
        viewModelScope.launch {
            val selected = _uiState.value.selectedPost
            if (selected != null && selected.id == postId) {
                val nextBookmarked = !selected.isBookmarked
                
                socialRepository.updatePostBookmarkLocally(postId, nextBookmarked)
                _uiState.update { it.copy(selectedPost = selected.copy(isBookmarked = nextBookmarked)) }

                socialRepository.bookmarkPost(postId).collect { resource ->
                    if (resource is Resource.Error) {
                        socialRepository.updatePostBookmarkLocally(postId, selected.isBookmarked)
                        _uiState.update { it.copy(selectedPost = selected) }
                        _toastMessage.value = "Failed to bookmark: ${resource.message}"
                    } else if (resource is Resource.Success) {
                        _toastMessage.value = "Bookmarked successfully"
                    }
                }
                return@launch
            }

            socialRepository.bookmarkPost(postId).collect { resource ->
                if (resource is Resource.Success) {
                    _toastMessage.value = "Bookmarked successfully"
                    _uiState.update { it.copy(refreshTrigger = it.refreshTrigger + 1) }
                } else if (resource is Resource.Error) {
                    _toastMessage.value = "Failed to bookmark: ${resource.message}"
                }
            }
        }
    }

    fun deletePost(postId: String, currentUserId: String? = null, currentUserHandle: String? = null) {
        viewModelScope.launch {
            val targetPost = _uiState.value.selectedPost?.takeIf { it.id == postId }
            if (targetPost != null && !currentUserId.isNullOrEmpty() && !targetPost.isOwnedBy(currentUserId, currentUserHandle)) {
                _toastMessage.value = "You can only delete your own posts"
                return@launch
            }

            socialRepository.deletePost(postId).collect { res ->
                if (res is Resource.Success) {
                    _toastMessage.value = "Post deleted"
                    _uiState.update { state ->
                        state.copy(
                            refreshTrigger = state.refreshTrigger + 1,
                            selectedPost = if (state.selectedPost?.id == postId) null else state.selectedPost
                        )
                    }
                } else if (res is Resource.Error) {
                    _toastMessage.value = "Failed to delete: ${res.message}"
                }
            }
        }
    }

    fun toggleCommentsLock(postId: String, currentLockStatus: Boolean) {
        val newLockStatus = !currentLockStatus
        viewModelScope.launch {
            socialRepository.toggleRepliesLock(postId, newLockStatus).collect { res ->
                if (res is Resource.Success) {
                    _toastMessage.value = if (newLockStatus) "Comments turned off" else "Comments turned on"
                    _uiState.update { state ->
                        val current = state.selectedPost
                        if (current != null && current.id == postId) {
                            state.copy(selectedPost = current.copy(repliesLocked = newLockStatus))
                        } else state
                    }
                } else if (res is Resource.Error) {
                    _toastMessage.value = res.message ?: "Failed to update comment settings"
                }
            }
        }
    }

    fun reportPost(postId: String, reason: String) {
        viewModelScope.launch {
            socialRepository.reportPost(postId, reason).collect { res ->
                if (res is Resource.Success) {
                    _toastMessage.value = "Report submitted. Thank you for keeping our community safe!"
                } else if (res is Resource.Error) {
                    _toastMessage.value = "Could not submit report. Try again."
                }
            }
        }
    }

    fun likePostReply(replyId: String) { viewModelScope.launch { socialRepository.likePostReply(replyId).collect { } } }
    fun repostPostReply(replyId: String) { viewModelScope.launch { socialRepository.repostPostReply(replyId).collect { } } }
    fun bookmarkPostReply(replyId: String) { viewModelScope.launch { socialRepository.bookmarkPostReply(replyId).collect { } } }

    fun deletePostReply(replyId: String, parentPostId: String? = null, currentUserId: String? = null, currentUserHandle: String? = null) {
        viewModelScope.launch {
            val targetReply = _uiState.value.selectedPost?.replies?.find { it.id == replyId }
            if (targetReply != null && !currentUserId.isNullOrEmpty() && !targetReply.isOwnedBy(currentUserId, currentUserHandle)) {
                _toastMessage.value = "You can only delete your own comments"
                return@launch
            }

            socialRepository.deletePostReply(replyId).collect { res ->
                if (res is Resource.Success) {
                    _toastMessage.value = "Reply deleted"
                    _uiState.update { state ->
                        val currentPost = state.selectedPost
                        val updatedReplies = currentPost?.replies?.filter { it.id != replyId } ?: emptyList()
                        val updatedShortReplies = (_shortReplies.value.data ?: emptyList()).filter { it.id != replyId }
                        _shortReplies.value = Resource.Success(updatedShortReplies)
                        
                        state.copy(
                            refreshTrigger = state.refreshTrigger + 1,
                            selectedPost = currentPost?.copy(
                                replies = updatedReplies,
                                repliesCount = Math.max(0, currentPost.repliesCount - 1)
                            )
                        )
                    }
                    val target = parentPostId ?: _uiState.value.selectedPost?.id
                    if (target != null) {
                        fetchReplies(target)
                    }
                } else if (res is Resource.Error) {
                    _toastMessage.value = "Failed to delete: ${res.message}"
                }
            }
        }
    }
    
    fun onAdRevenueLogged(postId: String, revenue: Double, adUnitId: String) {
        viewModelScope.launch {
            socialRepository.trackAdRevenue(postId, revenue, adUnitId).collect { }
        }
    }

    fun selectPost(post: Post?) {
        _uiState.update { it.copy(selectedPost = post) }
        if (post != null) {
            viewPost(post.id)
            fetchReplies(post.id)
        }
    }

    fun selectPostById(postId: String) {
        viewModelScope.launch {
            // If already loading or selected this post, don't restart
            if (_uiState.value.selectedPost?.id == postId) return@launch
            
            // Clear previous so UI shows loading state
            _uiState.update { it.copy(selectedPost = null) }
            
            socialRepository.getPostById(postId).collect { res ->
                if (res is Resource.Success && res.data != null) {
                    _uiState.update { it.copy(errorMessage = null) }
                    selectPost(res.data)
                } else if (res is Resource.Error) {
                    android.util.Log.e("MediaViewModel", "Failed to load post $postId: ${res.message}")
                    _uiState.update { it.copy(errorMessage = res.message ?: "Failed to load post") }
                } else if (res is Resource.Loading) {
                    _uiState.update { it.copy(errorMessage = null) }
                }
            }
        }
    }

    fun fetchShortReplies(postId: String) {
        android.util.Log.d("MediaViewModel", "fetchShortReplies called for post: $postId")
        shortRepliesPostId = postId
        viewModelScope.launch {
            _shortReplies.value = Resource.Loading()
            socialRepository.getReplies(postId).collect { resource ->
                android.util.Log.d("MediaViewModel", "fetchShortReplies received resource: ${resource::class.simpleName}, count=${resource.data?.size ?: 0}")
                if (shortRepliesPostId == postId) {
                    _shortReplies.value = resource
                }
            }
        }
    }

    private fun fetchReplies(postId: String) {
        viewModelScope.launch {
            socialRepository.getReplies(postId).collect { resource ->
                if (resource is Resource.Success) {
                    _uiState.update { state ->
                        val current = state.selectedPost
                        if (current != null && current.id == postId) {
                            state.copy(selectedPost = current.copy(replies = nestReplies(postId, resource.data ?: emptyList())))
                        } else state
                    }
                }
            }
        }
    }

    fun getPostByIdFlow(postId: String): Flow<Resource<Post>> {
        return socialRepository.getPostById(postId)
    }

    fun followUser(userId: String) {
        val currentUserId = try { 
            com.tpsk.tj.common.util.ContextProvider.context.getSharedPreferences("session", android.content.Context.MODE_PRIVATE).getString("user_id", "")
        } catch(_: Exception) { "" }
        
        if (userId == currentUserId) {
            android.util.Log.w("MediaViewModel", "Attempted to follow self: $userId")
            return
        }

        viewModelScope.launch {
            // Local optimistic update
            socialRepository.updateAuthorFollowStatusLocally(userId, true)
            
            socialRepository.followUser(userId).collect { resource ->
                if (resource is Resource.Success) {
                    fetchSuggestedUsers()
                    _toastMessage.value = "Followed user"
                } else if (resource is Resource.Error) {
                    // Rollback on error
                    socialRepository.updateAuthorFollowStatusLocally(userId, false)
                    _toastMessage.value = "Failed to follow: ${resource.message}"
                }
            }
        }
    }

    fun unfollowUser(userId: String) {
        viewModelScope.launch {
            // Local optimistic update
            socialRepository.updateAuthorFollowStatusLocally(userId, false)
            
            socialRepository.unfollowUser(userId).collect { resource ->
                if (resource is Resource.Success) {
                    fetchSuggestedUsers()
                    _toastMessage.value = "Unfollowed user"
                } else if (resource is Resource.Error) {
                    // Rollback on error
                    socialRepository.updateAuthorFollowStatusLocally(userId, true)
                    _toastMessage.value = "Failed to unfollow: ${resource.message}"
                }
            }
        }
    }
    fun votePoll(postId: String, optionId: String) { viewModelScope.launch { socialRepository.votePoll(postId, optionId).collect { } } }

    fun setGlobalPlaybackPaused(paused: Boolean) {
        _isGlobalPlaybackPaused.value = paused
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    override fun onCleared() {
        postWebSocketClient.disconnect(feedRefreshListener)
        super.onCleared()
    }
}
