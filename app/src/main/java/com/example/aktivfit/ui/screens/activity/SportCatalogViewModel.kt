package com.example.aktivfit.ui.screens.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel untuk [SportCatalogScreen] yang mengamati katalog olahraga offline-first
 * dari [CatalogRepository] serta mengelola pencarian, filter kategori, dan detail pilihan olahraga.
 */
@HiltViewModel
class SportCatalogViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SportCatalogUiState())
    val uiState: StateFlow<SportCatalogUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeSports()
    }

    fun observeSports() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            catalogRepository.observeSports()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.message
                                ?: "Gagal memuat katalog olahraga."
                        )
                    }
                }
                .collect { items ->
                    _uiState.update { current ->
                        val refreshedSelection = current.selectedSportForDetail?.let { selected ->
                            items.find { it.id == selected.id } ?: selected
                        }
                        current.copy(
                            sports = items,
                            selectedSportForDetail = refreshedSelection,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onSelectCategory(category: SportCategoryFilter) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onSelectSport(sport: SportItem) {
        _uiState.update { it.copy(selectedSportForDetail = sport) }
    }

    fun onDismissDetail() {
        _uiState.update { it.copy(selectedSportForDetail = null) }
    }
}
