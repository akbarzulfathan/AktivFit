package com.example.aktivfit.ui.screens.explore

import com.example.aktivfit.domain.model.RoutePoint
import com.example.aktivfit.domain.model.SportVenue
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueRouteInfo

/**
 * Mode tampilan utama pada layar Eksplorasi Lapangan Terdekat.
 */
enum class ExploreViewMode {
    MAP,
    LIST
}

/**
 * Koordinat fallback aman (Jakarta Pusat) saat pengguna memilih menjelajah tanpa izin GPS
 * atau ketika sinyal lokasi belum tersedia.
 */
val DEFAULT_EXPLORE_LOCATION = RoutePoint(
    latitude = -6.2088,
    longitude = 106.8456
)

/**
 * State immutable (UDF) untuk [ExploreVenuesScreen].
 */
data class ExploreVenuesUiState(
    val userLocation: RoutePoint = DEFAULT_EXPLORE_LOCATION,
    val hasRealGpsLocation: Boolean = false,
    val isLocationPermissionGranted: Boolean = false,
    val hasRequestedLocationPermission: Boolean = false,
    val isUsingDefaultArea: Boolean = false,
    val isLoadingLocation: Boolean = false,
    val isLoadingVenues: Boolean = false,
    val venues: List<SportVenue> = emptyList(),
    val searchQuery: String = "",
    val activeLiveSearchQuery: String? = null,
    val selectedCategory: VenueCategory = VenueCategory.ALL,
    val viewMode: ExploreViewMode = ExploreViewMode.MAP,
    val selectedVenue: SportVenue? = null,
    val showDetailSheet: Boolean = false,
    val activeRouteVenue: SportVenue? = null,
    val activeRouteInfo: VenueRouteInfo? = null,
    val isLoadingRoute: Boolean = false,
    val infoBannerMessage: String? = null,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val lastSearchedLat: Double? = null,
    val lastSearchedLon: Double? = null,
    val pendingMapCenterLat: Double? = null,
    val pendingMapCenterLon: Double? = null,
    val pendingSearchRadiusMeters: Int = 5000,
    val showSearchThisAreaButton: Boolean = false,
    val recenterToken: Int = 0,
    val focusVenueToken: Int = 0,
    val focusRouteToken: Int = 0
) {
    /**
     * Apakah layar perlu menampilkan kartu permintaan izin lokasi sebelum memuat peta/daftar.
     */
    val showLocationPermissionGate: Boolean
        get() = !isLocationPermissionGranted && !isUsingDefaultArea

    /**
     * Apakah hasil yang tampil saat ini berasal dari pencarian aktif (Live Search).
     */
    val isShowingLiveSearchResults: Boolean
        get() = !activeLiveSearchQuery.isNullOrBlank() &&
            searchQuery.trim().equals(activeLiveSearchQuery.trim(), ignoreCase = true)

    /**
     * Pusat pencarian efektif (mengikuti peta yang digeser, pencarian terakhir, atau lokasi pengguna).
     */
    val effectiveSearchCenterLat: Double
        get() = pendingMapCenterLat ?: lastSearchedLat ?: userLocation.latitude

    val effectiveSearchCenterLon: Double
        get() = pendingMapCenterLon ?: lastSearchedLon ?: userLocation.longitude

    /**
     * Daftar lapangan hasil penyaringan kategori dan kata kunci pencarian.
     * Ketika hasil sedang berasal dari Live Search yang sama persis dengan [searchQuery],
     * hasil langsung ditampilkan tanpa membuang kecocokan multi-kata dari Photon/Nominatim.
     */
    val filteredVenues: List<SportVenue>
        get() {
            val normalizedQuery = searchQuery.trim().lowercase()
            val skipLocalTextFilter = isShowingLiveSearchResults

            return venues.filter { venue ->
                val matchesCategory = selectedCategory == VenueCategory.ALL ||
                    venue.category == selectedCategory
                val matchesQuery = skipLocalTextFilter ||
                    normalizedQuery.isBlank() ||
                    venue.name.lowercase().contains(normalizedQuery) ||
                    venue.address.lowercase().contains(normalizedQuery) ||
                    venue.sportType.lowercase().contains(normalizedQuery) ||
                    venue.category.displayName.lowercase().contains(normalizedQuery)
                matchesCategory && matchesQuery
            }
        }
}
