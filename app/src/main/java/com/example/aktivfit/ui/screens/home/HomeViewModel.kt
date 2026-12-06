package com.example.aktivfit.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.repository.CatalogRepository
import com.example.aktivfit.domain.repository.DashboardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel untuk layar Beranda (Dashboard) yang mengobservasi [DashboardRepository]
 * serta rekomendasi produk dari [CatalogRepository] dan mengekspos [HomeUiState] secara reaktif.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val dashboardRepository: DashboardRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeDashboard()
    }

    private fun observeDashboard() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            combine(
                dashboardRepository.observeDashboardSummary(),
                catalogRepository.observeShopProducts().catch { emit(emptyList()) },
                searchQueryFlow
            ) { summary, products, query ->
                HomeUiState.Success(
                    summary = summary,
                    searchQuery = query,
                    recommendedProducts = products.take(MAX_RECOMMENDED_PRODUCTS)
                ) as HomeUiState
            }
                .catch { throwable ->
                    emit(
                        HomeUiState.Error(
                            message = throwable.message
                                ?: "Gagal memuat ringkasan kebugaran harian."
                        )
                    )
                }
                .collect { state ->
                    _uiState.value = state
                }
        }
    }

    private companion object {
        const val MAX_RECOMMENDED_PRODUCTS = 6
    }

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun onRetry() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            runCatching { dashboardRepository.refreshDashboard() }
                .onSuccess { observeDashboard() }
                .onFailure { throwable ->
                    _uiState.value = HomeUiState.Error(
                        message = throwable.message
                            ?: "Gagal menyegarkan data kebugaran harian."
                    )
                }
        }
    }
}
