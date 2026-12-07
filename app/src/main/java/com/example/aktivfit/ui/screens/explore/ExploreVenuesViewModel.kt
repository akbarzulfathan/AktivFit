package com.example.aktivfit.ui.screens.explore

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.SportVenue
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.repository.VenueRepository
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

/**
 * ViewModel untuk fitur Eksplorasi Lapangan & Fasilitas Olahraga Terdekat (Hybrid Venue Search).
 * Mengelola izin lokasi, pengambilan posisi via [FusedLocationProviderClient], pencarian Hybrid
 * (Firestore `venues` + Overpass + Photon + Nominatim Live Search), fitur "Telusuri area ini"
 * saat peta digeser > 500 m, filter kategori, serta rute OSRM.
 */
@HiltViewModel
class ExploreVenuesViewModel @Inject constructor(
    private val application: Application,
    private val venueRepository: VenueRepository,
    private val fusedLocationClient: FusedLocationProviderClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ExploreVenuesUiState(
            isLocationPermissionGranted = hasLocationPermission(application)
        )
    )
    val uiState: StateFlow<ExploreVenuesUiState> = _uiState.asStateFlow()

    private var fetchVenuesJob: Job? = null
    private var fetchRouteJob: Job? = null

    /**
     * Menyimpan daftar venue area terakhir sebelum pengguna menjalankan Live Search,
     * agar saat kotak pencarian dikosongkan daftar area segera pulih tanpa perlu menunggu ulang.
     */
    private var lastAreaVenuesCache: List<SportVenue> = emptyList()

    init {
        if (_uiState.value.isLocationPermissionGranted) {
            fetchCurrentLocationAndLoadVenues()
        }
    }

    /**
     * Memeriksa ulang status izin lokasi saat layar kembali aktif (mis. setelah membuka Pengaturan).
     */
    fun refreshPermissionStatus() {
        val granted = hasLocationPermission(application)
        val wasGranted = _uiState.value.isLocationPermissionGranted
        _uiState.update { it.copy(isLocationPermissionGranted = granted) }

        if (granted && (!wasGranted || (_uiState.value.venues.isEmpty() && !_uiState.value.isLoadingVenues))) {
            fetchCurrentLocationAndLoadVenues()
        }
    }

    /**
     * Menangani hasil dialog permintaan izin lokasi dari UI.
     */
    fun onLocationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                isLocationPermissionGranted = granted,
                hasRequestedLocationPermission = true
            )
        }
        if (granted) {
            fetchCurrentLocationAndLoadVenues()
        }
    }

    /**
     * Memungkinkan pengguna tetap menjelajah lapangan di area default (Jakarta Pusat)
     * meskipun izin lokasi ditolak.
     */
    fun onExploreWithDefaultLocation() {
        _uiState.update {
            it.copy(
                isUsingDefaultArea = true,
                userLocation = DEFAULT_EXPLORE_LOCATION,
                hasRealGpsLocation = false,
                activeLiveSearchQuery = null,
                showSearchThisAreaButton = false,
                pendingMapCenterLat = null,
                pendingMapCenterLon = null,
                infoBannerMessage = "Menjelajah area default (Jakarta Pusat). Aktifkan izin lokasi kapan saja untuk hasil sekitar Anda.",
                recenterToken = it.recenterToken + 1
            )
        }
        loadNearbyVenues(
            searchLat = DEFAULT_EXPLORE_LOCATION.latitude,
            searchLon = DEFAULT_EXPLORE_LOCATION.longitude,
            radiusMeters = DEFAULT_SEARCH_RADIUS_METERS,
            keepDefaultLocationNote = true
        )
    }

    /**
     * Menerima perubahan pusat peta & radius layar akibat geseran/zoom manual pengguna.
     * Menampilkan tombol "Telusuri area ini" hanya bila jaraknya > 500 meter dari pencarian terakhir.
     */
    fun onUserMovedMap(
        centerLat: Double,
        centerLon: Double,
        estimatedRadiusMeters: Int
    ) {
        val currentState = _uiState.value
        if (currentState.showLocationPermissionGate) return

        val refLat = currentState.lastSearchedLat ?: currentState.userLocation.latitude
        val refLon = currentState.lastSearchedLon ?: currentState.userLocation.longitude
        val movedDistanceMeters = computeDistanceMeters(refLat, refLon, centerLat, centerLon)
        val safeRadius = estimatedRadiusMeters.coerceIn(
            MIN_SEARCH_RADIUS_METERS,
            MAX_SEARCH_RADIUS_METERS
        )

        _uiState.update {
            it.copy(
                pendingMapCenterLat = centerLat,
                pendingMapCenterLon = centerLon,
                pendingSearchRadiusMeters = safeRadius,
                showSearchThisAreaButton = movedDistanceMeters > SEARCH_AREA_TRIGGER_DISTANCE_METERS
            )
        }
    }

    /**
     * Menjalankan pencarian Hybrid baru pada koordinat pusat peta terbaru
     * saat tombol mengambang "Telusuri area ini" ditekan.
     */
    fun onSearchThisArea() {
        val state = _uiState.value
        val targetLat = state.pendingMapCenterLat ?: return
        val targetLon = state.pendingMapCenterLon ?: return
        val targetRadius = state.pendingSearchRadiusMeters.coerceIn(
            MIN_SEARCH_RADIUS_METERS,
            MAX_SEARCH_RADIUS_METERS
        )

        val liveQuery = state.searchQuery.trim()
        _uiState.update {
            it.copy(
                showSearchThisAreaButton = false,
                selectedVenue = null,
                showDetailSheet = false
            )
        }

        if (!state.activeLiveSearchQuery.isNullOrBlank() && liveQuery.isNotBlank()) {
            executeLiveSearch(
                query = liveQuery,
                searchLat = targetLat,
                searchLon = targetLon
            )
        } else {
            loadNearbyVenues(
                searchLat = targetLat,
                searchLon = targetLon,
                radiusMeters = targetRadius,
                keepDefaultLocationNote = false
            )
        }
    }

    fun onRefreshArea() {
        val state = _uiState.value
        if (state.showSearchThisAreaButton &&
            state.pendingMapCenterLat != null &&
            state.pendingMapCenterLon != null
        ) {
            onSearchThisArea()
            return
        }

        if (!state.activeLiveSearchQuery.isNullOrBlank() && state.searchQuery.isNotBlank()) {
            executeLiveSearch(
                query = state.searchQuery.trim(),
                searchLat = state.effectiveSearchCenterLat,
                searchLon = state.effectiveSearchCenterLon
            )
            return
        }

        val lastLat = state.lastSearchedLat
        val lastLon = state.lastSearchedLon
        if (lastLat != null && lastLon != null) {
            loadNearbyVenues(
                searchLat = lastLat,
                searchLon = lastLon,
                radiusMeters = state.pendingSearchRadiusMeters.coerceIn(
                    MIN_SEARCH_RADIUS_METERS,
                    MAX_SEARCH_RADIUS_METERS
                ),
                keepDefaultLocationNote = !state.hasRealGpsLocation
            )
            return
        }

        val granted = hasLocationPermission(application)
        if (granted) {
            _uiState.update { it.copy(isLocationPermissionGranted = true) }
            fetchCurrentLocationAndLoadVenues()
        } else {
            loadNearbyVenues(
                searchLat = state.userLocation.latitude,
                searchLon = state.userLocation.longitude,
                radiusMeters = DEFAULT_SEARCH_RADIUS_METERS,
                keepDefaultLocationNote = !state.hasRealGpsLocation
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        val wasLiveSearching = !_uiState.value.activeLiveSearchQuery.isNullOrBlank()
        if (query.isBlank() && wasLiveSearching) {
            fetchVenuesJob?.cancel()
            _uiState.update { state ->
                state.copy(
                    searchQuery = "",
                    activeLiveSearchQuery = null,
                    isLoadingVenues = false,
                    venues = lastAreaVenuesCache,
                    errorMessage = null,
                    infoBannerMessage = if (!state.hasRealGpsLocation && state.isUsingDefaultArea) {
                        "Menjelajah area default (Jakarta Pusat). Aktifkan izin lokasi kapan saja untuk hasil sekitar Anda."
                    } else {
                        null
                    }
                )
            }
            if (lastAreaVenuesCache.isEmpty()) {
                val state = _uiState.value
                loadNearbyVenues(
                    searchLat = state.effectiveSearchCenterLat,
                    searchLon = state.effectiveSearchCenterLon,
                    radiusMeters = state.pendingSearchRadiusMeters.coerceIn(
                        MIN_SEARCH_RADIUS_METERS,
                        MAX_SEARCH_RADIUS_METERS
                    ),
                    keepDefaultLocationNote = !state.hasRealGpsLocation
                )
            }
            return
        }

        _uiState.update { it.copy(searchQuery = query) }
    }

    /**
     * Menjalankan Live Search gabungan (Firestore `venues` + Photon + Nominatim OSM)
     * saat pengguna menekan aksi Search dari keyboard atau tombol ikon cari.
     */
    fun onSubmitSearch() {
        val state = _uiState.value
        val trimmedQuery = state.searchQuery.trim()
        if (trimmedQuery.isBlank()) {
            onSearchQueryChange("")
            return
        }

        executeLiveSearch(
            query = trimmedQuery,
            searchLat = state.effectiveSearchCenterLat,
            searchLon = state.effectiveSearchCenterLon
        )
    }

    private fun executeLiveSearch(
        query: String,
        searchLat: Double,
        searchLon: Double
    ) {
        fetchVenuesJob?.cancel()
        val currentState = _uiState.value
        val distanceOriginLat = if (currentState.hasRealGpsLocation) {
            currentState.userLocation.latitude
        } else {
            searchLat
        }
        val distanceOriginLon = if (currentState.hasRealGpsLocation) {
            currentState.userLocation.longitude
        } else {
            searchLon
        }

        fetchVenuesJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingVenues = true,
                    selectedCategory = VenueCategory.ALL,
                    selectedVenue = null,
                    showDetailSheet = false,
                    showSearchThisAreaButton = false,
                    errorMessage = null
                )
            }

            try {
                val result = venueRepository.searchVenuesByQuery(
                    query = query,
                    latitude = searchLat,
                    longitude = searchLon,
                    distanceOriginLat = distanceOriginLat,
                    distanceOriginLon = distanceOriginLon
                )
                val firstResult = result.venues.firstOrNull()

                _uiState.update { state ->
                    state.copy(
                        isLoadingVenues = false,
                        venues = result.venues,
                        activeLiveSearchQuery = query,
                        selectedVenue = firstResult,
                        showDetailSheet = false,
                        lastSearchedLat = searchLat,
                        lastSearchedLon = searchLon,
                        pendingMapCenterLat = null,
                        pendingMapCenterLon = null,
                        showSearchThisAreaButton = false,
                        focusVenueToken = if (firstResult != null) {
                            state.focusVenueToken + 1
                        } else {
                            state.focusVenueToken
                        },
                        infoBannerMessage = if (result.venues.isNotEmpty()) {
                            "Menampilkan ${result.venues.size} hasil pencarian \"$query\"."
                        } else {
                            null
                        },
                        errorMessage = result.errorMessage
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingVenues = false,
                        activeLiveSearchQuery = query,
                        lastSearchedLat = searchLat,
                        lastSearchedLon = searchLon,
                        showSearchThisAreaButton = false,
                        errorMessage = "Gagal menjalankan pencarian \"$query\". Periksa koneksi internet atau cari di Google Maps."
                    )
                }
            }
        }
    }

    fun onSelectCategory(category: VenueCategory) {
        _uiState.update { state ->
            val currentSelected = state.selectedVenue
            val keepSelected = currentSelected != null &&
                (category == VenueCategory.ALL || currentSelected.category == category)
            state.copy(
                selectedCategory = category,
                selectedVenue = if (keepSelected) currentSelected else null,
                showDetailSheet = if (keepSelected) state.showDetailSheet else false
            )
        }
    }

    fun onToggleViewMode(mode: ExploreViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun onSelectVenue(venue: SportVenue, openDetailSheet: Boolean = true) {
        _uiState.update {
            it.copy(
                selectedVenue = venue,
                showDetailSheet = openDetailSheet,
                focusVenueToken = it.focusVenueToken + 1
            )
        }
    }

    fun onDismissDetailSheet() {
        _uiState.update { it.copy(showDetailSheet = false) }
    }

    /**
     * Mengembalikan kamera ke lokasi GPS pengguna tanpa memunculkan tombol "Telusuri area ini".
     */
    fun onRecenterMap() {
        val granted = hasLocationPermission(application)
        if (granted && !_uiState.value.hasRealGpsLocation && !_uiState.value.isLoadingLocation) {
            fetchCurrentLocationAndLoadVenues()
        } else {
            _uiState.update {
                it.copy(
                    showSearchThisAreaButton = false,
                    pendingMapCenterLat = null,
                    pendingMapCenterLon = null,
                    recenterToken = it.recenterToken + 1
                )
            }
        }
    }

    /**
     * Memanggil OSRM Routing API untuk menampilkan garis rute di peta beserta jarak & estimasi menit.
     */
    fun onViewRoute(venue: SportVenue) {
        fetchRouteJob?.cancel()
        val origin = _uiState.value.userLocation
        _uiState.update {
            it.copy(
                selectedVenue = venue,
                isLoadingRoute = true,
                errorMessage = null
            )
        }

        fetchRouteJob = viewModelScope.launch {
            try {
                val routeInfo = venueRepository.getRouteToVenue(
                    originLat = origin.latitude,
                    originLon = origin.longitude,
                    destinationLat = venue.latitude,
                    destinationLon = venue.longitude
                )
                val fallbackNotice = if (routeInfo.isFallbackStraightLine) {
                    "Server rute sedang sibuk. Menampilkan estimasi garis lurus menuju ${venue.name}."
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        activeRouteVenue = venue,
                        activeRouteInfo = routeInfo,
                        isLoadingRoute = false,
                        viewMode = ExploreViewMode.MAP,
                        showDetailSheet = false,
                        focusRouteToken = it.focusRouteToken + 1,
                        snackbarMessage = fallbackNotice
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingRoute = false,
                        snackbarMessage = "Gagal memuat rute saat ini. Coba beberapa saat lagi."
                    )
                }
            }
        }
    }

    fun onClearActiveRoute() {
        fetchRouteJob?.cancel()
        _uiState.update {
            it.copy(
                activeRouteVenue = null,
                activeRouteInfo = null,
                isLoadingRoute = false
            )
        }
    }

    fun onSnackbarShown() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun onShowMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun fetchCurrentLocationAndLoadVenues() {
        fetchVenuesJob?.cancel()
        fetchVenuesJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingLocation = true,
                    isLoadingVenues = true,
                    activeLiveSearchQuery = null,
                    showSearchThisAreaButton = false,
                    pendingMapCenterLat = null,
                    pendingMapCenterLon = null,
                    errorMessage = null
                )
            }

            val gpsPoint = acquireBestLocation()
            val resolvedLocation = gpsPoint ?: _uiState.value.userLocation
            val gotRealGps = gpsPoint != null

            _uiState.update {
                it.copy(
                    userLocation = resolvedLocation,
                    hasRealGpsLocation = gotRealGps || it.hasRealGpsLocation,
                    isLoadingLocation = false,
                    recenterToken = it.recenterToken + 1
                )
            }

            loadNearbyVenuesInternal(
                searchLat = resolvedLocation.latitude,
                searchLon = resolvedLocation.longitude,
                radiusMeters = DEFAULT_SEARCH_RADIUS_METERS,
                keepDefaultLocationNote = !gotRealGps && !_uiState.value.hasRealGpsLocation
            )
        }
    }

    private fun loadNearbyVenues(
        searchLat: Double,
        searchLon: Double,
        radiusMeters: Int,
        keepDefaultLocationNote: Boolean
    ) {
        fetchVenuesJob?.cancel()
        fetchVenuesJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingVenues = true,
                    activeLiveSearchQuery = null,
                    showSearchThisAreaButton = false,
                    errorMessage = null
                )
            }
            loadNearbyVenuesInternal(
                searchLat = searchLat,
                searchLon = searchLon,
                radiusMeters = radiusMeters,
                keepDefaultLocationNote = keepDefaultLocationNote
            )
        }
    }

    private suspend fun loadNearbyVenuesInternal(
        searchLat: Double,
        searchLon: Double,
        radiusMeters: Int,
        keepDefaultLocationNote: Boolean
    ) {
        val currentState = _uiState.value
        val distanceOriginLat = if (currentState.hasRealGpsLocation) {
            currentState.userLocation.latitude
        } else {
            searchLat
        }
        val distanceOriginLon = if (currentState.hasRealGpsLocation) {
            currentState.userLocation.longitude
        } else {
            searchLon
        }

        try {
            val result = venueRepository.getNearbyVenues(
                latitude = searchLat,
                longitude = searchLon,
                radiusMeters = radiusMeters,
                distanceOriginLat = distanceOriginLat,
                distanceOriginLon = distanceOriginLon
            )
            lastAreaVenuesCache = result.venues

            val bannerMessage = when {
                result.errorMessage != null -> null
                result.infoMessage != null && result.venues.isNotEmpty() -> result.infoMessage
                keepDefaultLocationNote -> "Sinyal GPS belum tersedia. Menampilkan fasilitas di sekitar area default."
                else -> null
            }

            _uiState.update { state ->
                val updatedSelected = state.selectedVenue?.let { oldSelected ->
                    result.venues.firstOrNull { it.id == oldSelected.id }
                }
                state.copy(
                    isLoadingVenues = false,
                    venues = result.venues,
                    activeLiveSearchQuery = null,
                    selectedVenue = updatedSelected,
                    lastSearchedLat = searchLat,
                    lastSearchedLon = searchLon,
                    pendingMapCenterLat = null,
                    pendingMapCenterLon = null,
                    showSearchThisAreaButton = false,
                    infoBannerMessage = bannerMessage,
                    errorMessage = result.errorMessage
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    isLoadingVenues = false,
                    lastSearchedLat = searchLat,
                    lastSearchedLon = searchLon,
                    showSearchThisAreaButton = false,
                    errorMessage = "Gagal memuat daftar lapangan olahraga. Periksa koneksi internet lalu coba lagi."
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun acquireBestLocation(): RoutePoint? {
        if (!hasLocationPermission(application)) return null

        val currentLocation = withTimeoutOrNull(4500.milliseconds) {
            val cancellationTokenSource = CancellationTokenSource()
            try {
                fusedLocationClient
                    .getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        cancellationTokenSource.token
                    )
                    .await()
            } catch (ce: CancellationException) {
                cancellationTokenSource.cancel()
                throw ce
            } catch (_: Exception) {
                null
            }
        }

        if (currentLocation != null) {
            return RoutePoint(
                latitude = currentLocation.latitude,
                longitude = currentLocation.longitude,
                timestamp = currentLocation.time
            )
        }

        val lastLocation = withTimeoutOrNull(2000.milliseconds) {
            try {
                fusedLocationClient.lastLocation.await()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                null
            }
        }

        return lastLocation?.let {
            RoutePoint(
                latitude = it.latitude,
                longitude = it.longitude,
                timestamp = it.time
            )
        }
    }

    private fun computeDistanceMeters(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): Double {
        return runCatching {
            val result = FloatArray(1)
            Location.distanceBetween(startLat, startLon, endLat, endLon, result)
            result[0].toDouble()
        }.getOrElse {
            val earthRadiusMeters = 6_371_000.0
            val dLat = Math.toRadians(endLat - startLat)
            val dLon = Math.toRadians(endLon - startLon)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(startLat)) * cos(Math.toRadians(endLat)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(max(0.0, 1.0 - a)))
            earthRadiusMeters * c
        }
    }

    companion object {
        private const val MIN_SEARCH_RADIUS_METERS = 3000
        private const val MAX_SEARCH_RADIUS_METERS = 10_000
        private const val DEFAULT_SEARCH_RADIUS_METERS = 5000
        private const val SEARCH_AREA_TRIGGER_DISTANCE_METERS = 500.0

        fun hasLocationPermission(context: Context): Boolean {
            val fineGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarseGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            return fineGranted || coarseGranted
        }
    }
}
