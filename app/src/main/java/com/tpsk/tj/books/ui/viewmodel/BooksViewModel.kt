package com.tpsk.tj.books.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tpsk.tj.books.data.BooksRepository
import com.tpsk.tj.books.model.BookListing
import com.tpsk.tj.common.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BooksUiState(
    val searchQuery: String = "",
    val selectedCategoryFilter: String = "All",
    val books: List<BookListing> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isCreatingListing: Boolean = false,
    val isSimulatedError: Boolean = false
)

@OptIn(FlowPreview::class)
@HiltViewModel
class BooksViewModel @Inject constructor(
    private val repository: BooksRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BooksUiState())
    val uiState: StateFlow<BooksUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _rawQuery = MutableStateFlow("")

    init {
        loadData()

        viewModelScope.launch {
            _rawQuery
                .debounce(250)
                .collect { query ->
                    _uiState.update { it.copy(searchQuery = query) }
                }
        }
    }

    fun setSearchQuery(query: String) {
        _rawQuery.value = query
    }

    fun setCategoryFilter(filter: String) {
        _uiState.update { it.copy(selectedCategoryFilter = filter) }
    }

    fun resetFilters() {
        _rawQuery.value = ""
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedCategoryFilter = "All",
                isSimulatedError = false,
                errorMessage = null
            )
        }
        loadData()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            if (_uiState.value.isSimulatedError) {
                _uiState.update { it.copy(isSimulatedError = false) }
            }
            loadData()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun triggerSimulatedError() {
        _uiState.update {
            it.copy(
                isSimulatedError = true,
                errorMessage = "Failed to load books repository. Network timeout."
            )
        }
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            repository.getBooks().collect { res ->
                if (res is Resource.Success) {
                    _uiState.update { it.copy(books = res.data ?: emptyList()) }
                } else if (res is Resource.Error) {
                    _uiState.update { it.copy(errorMessage = res.message ?: "Failed to load books") }
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun toggleSaveBook(bookId: String) {
        viewModelScope.launch {
            repository.toggleSaveBook(bookId).collect { res ->
                if (res is Resource.Success) {
                    val book = _uiState.value.books.find { it.id == bookId }
                    val saved = book?.isSaved == false
                    _toastMessage.emit(if (saved) "Added to Wishlist" else "Removed from Wishlist")
                    loadData()
                }
            }
        }
    }

    fun createBookListing(book: BookListing) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingListing = true) }
            repository.createBookListing(book).collect { res ->
                if (res is Resource.Success) {
                    _toastMessage.emit("Book listed successfully!")
                    loadData()
                } else if (res is Resource.Error) {
                    _toastMessage.emit(res.message ?: "Failed to list book")
                }
                _uiState.update { it.copy(isCreatingListing = false) }
            }
        }
    }
}
