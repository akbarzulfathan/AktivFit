package com.example.aktivfit.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.model.AdminVenue
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.WarmUpItem
import com.example.aktivfit.domain.repository.AdminRepository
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
 * ViewModel Panel Admin untuk mengelola CRUD real-time koleksi
 * `sports`, `warmups`, `shop_products`, dan `venues`.
 */
@HiltViewModel
class AdminViewModel @Inject constructor(
    private val adminRepository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private var sportsJob: Job? = null
    private var warmUpsJob: Job? = null
    private var shopJob: Job? = null
    private var venuesJob: Job? = null

    init {
        observeSports()
        observeWarmUps()
        observeShopProducts()
        observeVenues()
    }

    fun onSelectTab(tab: AdminTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun retryTab(tab: AdminTab) {
        when (tab) {
            AdminTab.SPORTS -> observeSports()
            AdminTab.WARMUPS -> observeWarmUps()
            AdminTab.SHOP -> observeShopProducts()
            AdminTab.VENUES -> observeVenues()
        }
    }

    private fun observeSports() {
        sportsJob?.cancel()
        sportsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSports = true, sportsError = null) }
            adminRepository.observeSports()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoadingSports = false,
                            sportsError = throwable.message
                                ?: "Gagal memuat daftar olahraga dari Firestore."
                        )
                    }
                }
                .collect { items ->
                    _uiState.update {
                        it.copy(
                            sports = items,
                            isLoadingSports = false,
                            sportsError = null
                        )
                    }
                }
        }
    }

    private fun observeWarmUps() {
        warmUpsJob?.cancel()
        warmUpsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWarmUps = true, warmUpsError = null) }
            adminRepository.observeWarmUps()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoadingWarmUps = false,
                            warmUpsError = throwable.message
                                ?: "Gagal memuat panduan pemanasan dari Firestore."
                        )
                    }
                }
                .collect { items ->
                    _uiState.update {
                        it.copy(
                            warmUps = items,
                            isLoadingWarmUps = false,
                            warmUpsError = null
                        )
                    }
                }
        }
    }

    private fun observeShopProducts() {
        shopJob?.cancel()
        shopJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingShop = true, shopError = null) }
            adminRepository.observeShopProducts()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoadingShop = false,
                            shopError = throwable.message
                                ?: "Gagal memuat produk toko dari Firestore."
                        )
                    }
                }
                .collect { items ->
                    _uiState.update {
                        it.copy(
                            shopProducts = items,
                            isLoadingShop = false,
                            shopError = null
                        )
                    }
                }
        }
    }

    private fun observeVenues() {
        venuesJob?.cancel()
        venuesJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingVenues = true, venuesError = null) }
            adminRepository.observeVenues()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoadingVenues = false,
                            venuesError = throwable.message
                                ?: "Gagal memuat daftar lapangan dari Firestore."
                        )
                    }
                }
                .collect { items ->
                    _uiState.update {
                        it.copy(
                            venues = items,
                            isLoadingVenues = false,
                            venuesError = null
                        )
                    }
                }
        }
    }

    fun saveSport(item: SportItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            val isEdit = item.id.isNotBlank()
            adminRepository.saveSport(item)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = if (isEdit) {
                                "Data olahraga berhasil diperbarui."
                            } else {
                                "Olahraga baru berhasil ditambahkan."
                            }
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menyimpan data olahraga."
                        )
                    }
                }
        }
    }

    fun deleteSport(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            adminRepository.deleteSport(id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = "Olahraga berhasil dihapus."
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menghapus olahraga."
                        )
                    }
                }
        }
    }

    fun saveWarmUp(item: WarmUpItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            val isEdit = item.id.isNotBlank()
            adminRepository.saveWarmUp(item)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = if (isEdit) {
                                "Panduan pemanasan berhasil diperbarui."
                            } else {
                                "Panduan pemanasan baru berhasil ditambahkan."
                            }
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menyimpan panduan pemanasan."
                        )
                    }
                }
        }
    }

    fun deleteWarmUp(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            adminRepository.deleteWarmUp(id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = "Panduan pemanasan berhasil dihapus."
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menghapus panduan pemanasan."
                        )
                    }
                }
        }
    }

    fun saveShopProduct(item: ShopProduct) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            val isEdit = item.id.isNotBlank()
            adminRepository.saveShopProduct(item)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = if (isEdit) {
                                "Produk toko berhasil diperbarui."
                            } else {
                                "Produk toko baru berhasil ditambahkan."
                            }
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menyimpan produk toko."
                        )
                    }
                }
        }
    }

    fun deleteShopProduct(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            adminRepository.deleteShopProduct(id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = "Produk toko berhasil dihapus."
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menghapus produk toko."
                        )
                    }
                }
        }
    }

    fun saveVenue(item: AdminVenue) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            val isEdit = item.id.isNotBlank()
            adminRepository.saveVenue(item)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = if (isEdit) {
                                "Data lapangan berhasil diperbarui."
                            } else {
                                "Lapangan baru berhasil ditambahkan."
                            }
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menyimpan data lapangan."
                        )
                    }
                }
        }
    }

    fun deleteVenue(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, snackbarMessage = null) }
            adminRepository.deleteVenue(id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = "Lapangan berhasil dihapus."
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            snackbarMessage = throwable.message ?: "Gagal menghapus lapangan."
                        )
                    }
                }
        }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
