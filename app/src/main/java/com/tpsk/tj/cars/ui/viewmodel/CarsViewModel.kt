package com.tpsk.tj.cars.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tpsk.tj.cars.data.CarsRepository
import com.tpsk.tj.cars.model.CarListing
import com.tpsk.tj.cars.model.CarsTab
import com.tpsk.tj.cars.model.PartListing
import com.tpsk.tj.common.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CarsUiState(
    val activeTab: CarsTab = CarsTab.CARS,
    val searchQuery: String = "",
    val selectedCarFilter: String = "All",
    val selectedPartFilter: String = "All",
    val cars: List<CarListing> = emptyList(),
    val parts: List<PartListing> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isCreatingListing: Boolean = false,
    val isSimulatedError: Boolean = false
)

@OptIn(FlowPreview::class)
@HiltViewModel
class CarsViewModel @Inject constructor(
    private val repository: CarsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CarsUiState())
    val uiState: StateFlow<CarsUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _rawQuery = MutableStateFlow("")

    init {
        loadData()

        // Debounce search input
        viewModelScope.launch {
            _rawQuery
                .debounce(250)
                .collect { query ->
                    _uiState.update { it.copy(searchQuery = query) }
                }
        }
    }

    fun setTab(tab: CarsTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _rawQuery.value = query
    }

    fun setCarFilter(filter: String) {
        _uiState.update { it.copy(selectedCarFilter = filter) }
    }

    fun setPartFilter(filter: String) {
        _uiState.update { it.copy(selectedPartFilter = filter) }
    }

    fun resetFilters() {
        _rawQuery.value = ""
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedCarFilter = "All",
                selectedPartFilter = "All",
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
                // If simulating error, clear error state on retry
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
                errorMessage = "Network connection failed. Could not fetch latest listings."
            )
        }
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            repository.getCars().collect { res ->
                if (res is Resource.Success) {
                    _uiState.update { it.copy(cars = res.data ?: emptyList()) }
                } else if (res is Resource.Error) {
                    _uiState.update { it.copy(errorMessage = res.message ?: "Failed to load cars") }
                }
            }

            repository.getParts().collect { res ->
                if (res is Resource.Success) {
                    _uiState.update { it.copy(parts = res.data ?: emptyList()) }
                } else if (res is Resource.Error) {
                    _uiState.update { it.copy(errorMessage = res.message ?: "Failed to load parts") }
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun toggleSaveCar(carId: String) {
        viewModelScope.launch {
            repository.toggleSaveCar(carId).collect { res ->
                if (res is Resource.Success) {
                    val car = _uiState.value.cars.find { it.id == carId }
                    val saved = car?.isSaved == false
                    _toastMessage.emit(if (saved) "Saved to Bookmarks" else "Removed from Bookmarks")
                    loadData()
                }
            }
        }
    }

    fun toggleSavePart(partId: String) {
        viewModelScope.launch {
            repository.toggleSavePart(partId).collect { res ->
                if (res is Resource.Success) {
                    val part = _uiState.value.parts.find { it.id == partId }
                    val saved = part?.isSaved == false
                    _toastMessage.emit(if (saved) "Saved to Bookmarks" else "Removed from Bookmarks")
                    loadData()
                }
            }
        }
    }

    fun createCarListing(car: CarListing) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingListing = true) }
            repository.createCarListing(car).collect { res ->
                if (res is Resource.Success) {
                    _toastMessage.emit("Car listing posted successfully!")
                    loadData()
                } else if (res is Resource.Error) {
                    _toastMessage.emit(res.message ?: "Failed to post listing")
                }
                _uiState.update { it.copy(isCreatingListing = false) }
            }
        }
    }

    fun createPartListing(part: PartListing) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingListing = true) }
            repository.createPartListing(part).collect { res ->
                if (res is Resource.Success) {
                    _toastMessage.emit("Part listing posted successfully!")
                    loadData()
                } else if (res is Resource.Error) {
                    _toastMessage.emit(res.message ?: "Failed to post listing")
                }
                _uiState.update { it.copy(isCreatingListing = false) }
            }
        }
    }
}
