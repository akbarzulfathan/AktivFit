package com.example.aktivfit.ui.screens.admin

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.aktivfit.domain.model.AdminVenue
import com.example.aktivfit.domain.model.ShopProduct
import com.example.aktivfit.domain.model.SportItem
import com.example.aktivfit.domain.model.VenueCategory
import com.example.aktivfit.domain.model.VenueCoordinateParser
import com.example.aktivfit.domain.model.WarmUpItem
import com.example.aktivfit.ui.components.GlassCard
import com.example.aktivfit.ui.theme.AktivFitTheme
import com.example.aktivfit.ui.utils.SportImageProvider
import com.example.aktivfit.ui.utils.sportIconFor
import java.text.NumberFormat
import java.util.Locale

private sealed interface AdminDeleteTarget {
    val label: String
    data class Sport(val item: SportItem) : AdminDeleteTarget {
        override val label: String = item.name
    }
    data class WarmUp(val item: WarmUpItem) : AdminDeleteTarget {
        override val label: String = item.title
    }
    data class Product(val item: ShopProduct) : AdminDeleteTarget {
        override val label: String = item.name
    }
    data class Venue(val item: AdminVenue) : AdminDeleteTarget {
        override val label: String = item.name
    }
}

@Composable
fun AdminDashboardScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdminViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbarMessage()
        }
    }

    AdminDashboardContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onSelectTab = viewModel::onSelectTab,
        onRetryTab = viewModel::retryTab,
        onSaveSport = viewModel::saveSport,
        onDeleteSport = viewModel::deleteSport,
        onSaveWarmUp = viewModel::saveWarmUp,
        onDeleteWarmUp = viewModel::deleteWarmUp,
        onSaveShopProduct = viewModel::saveShopProduct,
        onDeleteShopProduct = viewModel::deleteShopProduct,
        onSaveVenue = viewModel::saveVenue,
        onDeleteVenue = viewModel::deleteVenue,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardContent(
    uiState: AdminUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onSelectTab: (AdminTab) -> Unit,
    onRetryTab: (AdminTab) -> Unit,
    onSaveSport: (SportItem) -> Unit,
    onDeleteSport: (String) -> Unit,
    onSaveWarmUp: (WarmUpItem) -> Unit,
    onDeleteWarmUp: (String) -> Unit,
    onSaveShopProduct: (ShopProduct) -> Unit,
    onDeleteShopProduct: (String) -> Unit,
    onSaveVenue: (AdminVenue) -> Unit,
    onDeleteVenue: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = AktivFitTheme.colors

    var editingSport by remember { mutableStateOf<SportItem?>(null) }
    var showSportDialog by remember { mutableStateOf(false) }

    var editingWarmUp by remember { mutableStateOf<WarmUpItem?>(null) }
    var showWarmUpDialog by remember { mutableStateOf(false) }

    var editingProduct by remember { mutableStateOf<ShopProduct?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }

    var editingVenue by remember { mutableStateOf<AdminVenue?>(null) }
    var showVenueDialog by remember { mutableStateOf(false) }

    var deleteTarget by remember { mutableStateOf<AdminDeleteTarget?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Panel Admin",
                                style = MaterialTheme.typography.titleLarge,
                                color = extendedColors.textPrimary
                            )
                            Text(
                                text = "Kelola konten Firestore secara real-time",
                                style = MaterialTheme.typography.labelSmall,
                                color = extendedColors.textSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali",
                                tint = extendedColors.textPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                SecondaryScrollableTabRow(
                    selectedTabIndex = uiState.selectedTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = extendedColors.accentTeal,
                    edgePadding = 12.dp
                ) {
                    AdminTab.entries.forEach { tab ->
                        val selected = uiState.selectedTab == tab
                        Tab(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            text = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    color = if (selected) {
                                        extendedColors.accentTeal
                                    } else {
                                        extendedColors.textSecondary
                                    }
                                )
                            }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    when (uiState.selectedTab) {
                        AdminTab.SPORTS -> {
                            editingSport = null
                            showSportDialog = true
                        }
                        AdminTab.WARMUPS -> {
                            editingWarmUp = null
                            showWarmUpDialog = true
                        }
                        AdminTab.SHOP -> {
                            editingProduct = null
                            showProductDialog = true
                        }
                        AdminTab.VENUES -> {
                            editingVenue = null
                            showVenueDialog = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(text = uiState.selectedTab.addButtonLabel)
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                AdminTab.SPORTS -> {
                    AdminTabSection(
                        isLoading = uiState.isLoadingSports,
                        errorMessage = uiState.sportsError,
                        isEmpty = uiState.sports.isEmpty(),
                        emptyTitle = "Belum ada data olahraga",
                        emptyDescription = "Tambahkan kategori olahraga seperti Lari, Badminton, Futsal, atau Padel agar muncul di aplikasi.",
                        emptyIcon = Icons.Rounded.FitnessCenter,
                        onRetry = { onRetryTab(AdminTab.SPORTS) }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 16.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(items = uiState.sports, key = { it.id }) { sport ->
                                SportAdminCard(
                                    item = sport,
                                    onEdit = {
                                        editingSport = sport
                                        showSportDialog = true
                                    },
                                    onDelete = { deleteTarget = AdminDeleteTarget.Sport(sport) }
                                )
                            }
                        }
                    }
                }

                AdminTab.WARMUPS -> {
                    AdminTabSection(
                        isLoading = uiState.isLoadingWarmUps,
                        errorMessage = uiState.warmUpsError,
                        isEmpty = uiState.warmUps.isEmpty(),
                        emptyTitle = "Belum ada panduan pemanasan",
                        emptyDescription = "Tambahkan gerakan pemanasan beserta durasi dan instruksinya untuk membantu pengguna berolahraga dengan aman.",
                        emptyIcon = Icons.Rounded.SelfImprovement,
                        onRetry = { onRetryTab(AdminTab.WARMUPS) }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 16.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(items = uiState.warmUps, key = { it.id }) { warmUp ->
                                WarmUpAdminCard(
                                    item = warmUp,
                                    onEdit = {
                                        editingWarmUp = warmUp
                                        showWarmUpDialog = true
                                    },
                                    onDelete = { deleteTarget = AdminDeleteTarget.WarmUp(warmUp) }
                                )
                            }
                        }
                    }
                }

                AdminTab.SHOP -> {
                    AdminTabSection(
                        isLoading = uiState.isLoadingShop,
                        errorMessage = uiState.shopError,
                        isEmpty = uiState.shopProducts.isEmpty(),
                        emptyTitle = "Belum ada produk toko",
                        emptyDescription = "Tambahkan rekomendasi perlengkapan olahraga lengkap dengan harga dan tautan toko online.",
                        emptyIcon = Icons.Rounded.ShoppingBag,
                        onRetry = { onRetryTab(AdminTab.SHOP) }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 16.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(items = uiState.shopProducts, key = { it.id }) { product ->
                                ShopProductAdminCard(
                                    item = product,
                                    onEdit = {
                                        editingProduct = product
                                        showProductDialog = true
                                    },
                                    onDelete = { deleteTarget = AdminDeleteTarget.Product(product) }
                                )
                            }
                        }
                    }
                }

                AdminTab.VENUES -> {
                    AdminTabSection(
                        isLoading = uiState.isLoadingVenues,
                        errorMessage = uiState.venuesError,
                        isEmpty = uiState.venues.isEmpty(),
                        emptyTitle = "Belum ada data lapangan",
                        emptyDescription = "Tambahkan lapangan futsal, mini soccer, GOR badminton, gym, atau taman lari nyata agar langsung muncul pada peta Eksplor Lapangan.",
                        emptyIcon = Icons.Rounded.LocationOn,
                        onRetry = { onRetryTab(AdminTab.VENUES) }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 16.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(items = uiState.venues, key = { it.id }) { venue ->
                                VenueAdminCard(
                                    item = venue,
                                    onEdit = {
                                        editingVenue = venue
                                        showVenueDialog = true
                                    },
                                    onDelete = { deleteTarget = AdminDeleteTarget.Venue(venue) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSportDialog) {
        SportFormDialog(
            initial = editingSport,
            onDismiss = { showSportDialog = false },
            onSave = { item ->
                showSportDialog = false
                onSaveSport(item)
            }
        )
    }

    if (showWarmUpDialog) {
        WarmUpFormDialog(
            initial = editingWarmUp,
            onDismiss = { showWarmUpDialog = false },
            onSave = { item ->
                showWarmUpDialog = false
                onSaveWarmUp(item)
            }
        )
    }

    if (showProductDialog) {
        ShopProductFormDialog(
            initial = editingProduct,
            onDismiss = { showProductDialog = false },
            onSave = { item ->
                showProductDialog = false
                onSaveShopProduct(item)
            }
        )
    }

    if (showVenueDialog) {
        VenueFormDialog(
            initial = editingVenue,
            onDismiss = { showVenueDialog = false },
            onSave = { item ->
                showVenueDialog = false
                onSaveVenue(item)
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Hapus Item?",
                    style = MaterialTheme.typography.titleLarge,
                    color = extendedColors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Item \"${target.label}\" akan dihapus permanen dari Firestore. Tindakan ini tidak dapat dibatalkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is AdminDeleteTarget.Sport -> onDeleteSport(target.item.id)
                            is AdminDeleteTarget.WarmUp -> onDeleteWarmUp(target.item.id)
                            is AdminDeleteTarget.Product -> onDeleteShopProduct(target.item.id)
                            is AdminDeleteTarget.Venue -> onDeleteVenue(target.item.id)
                        }
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extendedColors.heartRateRose,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = "Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(
                        text = "Batal",
                        color = extendedColors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun AdminTabSection(
    isLoading: Boolean,
    errorMessage: String?,
    isEmpty: Boolean,
    emptyTitle: String,
    emptyDescription: String,
    emptyIcon: ImageVector,
    onRetry: () -> Unit,
    content: @Composable () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    when {
        isLoading -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = extendedColors.accentTeal)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Memuat data dari Firestore...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            }
        }

        errorMessage != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Gagal memuat data",
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(text = "Coba Lagi")
                    }
                }
            }
        }

        isEmpty -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(extendedColors.accentTealContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = emptyIcon,
                                contentDescription = null,
                                tint = extendedColors.accentTeal,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = emptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = extendedColors.textPrimary
                        )
                        Text(
                            text = emptyDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }
        }

        else -> content()
    }
}

@Composable
private fun SportAdminCard(
    item: SportItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val resolvedImageUrl = remember(item.name, item.category, item.imageUrl) {
        SportImageProvider.resolveSportImageUrl(
            sportName = item.name,
            category = item.category,
            customUrl = item.imageUrl
        )
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pratinjau foto olahraga (custom URL atau otomatis)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extendedColors.accentTealContainer),
                contentAlignment = Alignment.Center
            ) {
                if (isPreview) {
                    Icon(
                        imageVector = sportIconFor(item.name, item.category),
                        contentDescription = item.name,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(26.dp)
                    )
                } else {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(resolvedImageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Icon(
                                imageVector = sportIconFor(item.name, item.category),
                                contentDescription = null,
                                tint = extendedColors.accentTeal,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        error = {
                            Icon(
                                imageVector = sportIconFor(item.name, item.category),
                                contentDescription = null,
                                tint = extendedColors.accentTeal,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AdminChipBadge(
                        text = if (item.isOutdoor) "Outdoor" else "Indoor",
                        isAccent = item.isOutdoor
                    )
                }

                if (item.category.isNotBlank()) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.accentTeal
                    )
                }

                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = extendedColors.heartRateRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${item.caloriesPerMinute} kkal / menit",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = extendedColors.textSecondary
                    )
                }
            }

            AdminItemActions(onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun WarmUpAdminCard(
    item: WarmUpItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.sportCategory.isNotBlank()) {
                        AdminChipBadge(text = item.sportCategory, isAccent = true)
                    }
                    AdminChipBadge(text = item.difficulty, isAccent = false)
                }

                if (item.instructions.isNotBlank()) {
                    Text(
                        text = item.instructions,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${item.durationSeconds} detik",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = extendedColors.textSecondary
                    )
                }
            }

            AdminItemActions(onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun ShopProductAdminCard(
    item: ShopProduct,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val rupiahFormat = remember {
        NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply {
            maximumFractionDigits = 0
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.category.isNotBlank()) {
                        AdminChipBadge(text = item.category, isAccent = true)
                    }
                    if (item.storeName.isNotBlank()) {
                        AdminChipBadge(text = item.storeName, isAccent = false)
                    }
                }

                Text(
                    text = rupiahFormat.format(item.price),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = extendedColors.accentTeal,
                    fontWeight = FontWeight.Bold
                )

                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AdminItemActions(onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun AdminChipBadge(
    text: String,
    isAccent: Boolean
) {
    val extendedColors = AktivFitTheme.colors
    val bg = if (isAccent) {
        extendedColors.accentTealContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = if (isAccent) {
        extendedColors.accentTeal
    } else {
        extendedColors.textSecondary
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AdminItemActions(
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit item",
                tint = extendedColors.accentTeal
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Hapus item",
                tint = extendedColors.heartRateRose
            )
        }
    }
}

@Composable
private fun SportFormDialog(
    initial: SportItem?,
    onDismiss: () -> Unit,
    onSave: (SportItem) -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category.orEmpty()) }
    var caloriesText by remember { mutableStateOf((initial?.caloriesPerMinute ?: 8).toString()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var isOutdoor by remember { mutableStateOf(initial?.isOutdoor ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val fieldShape = RoundedCornerShape(12.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial == null) "Tambah Olahraga" else "Edit Olahraga",
                style = MaterialTheme.typography.titleLarge,
                color = extendedColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.heartRateRose
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Nama Olahraga") },
                    placeholder = { Text("Contoh: Lari, Badminton, Padel") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it; errorText = null },
                    label = { Text("Kategori") },
                    placeholder = { Text("Contoh: Kardio, Raket, Tim") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it; errorText = null },
                    label = { Text("Estimasi Kalori / Menit") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errorText = null },
                    label = { Text("Deskripsi Singkat") },
                    minLines = 2,
                    maxLines = 4,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it; errorText = null },
                    label = { Text("URL Gambar Olahraga (Opsional)") },
                    placeholder = { Text("https://...") },
                    supportingText = {
                        Text("Kosongkan untuk memakai foto otomatis sesuai jenis olahraga")
                    },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Aktivitas Outdoor (GPS)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.textPrimary
                        )
                        Text(
                            text = if (isOutdoor) "Di luar ruangan" else "Di dalam ruangan",
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary
                        )
                    }
                    Switch(
                        checked = isOutdoor,
                        onCheckedChange = { isOutdoor = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = extendedColors.accentTeal
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedCategory = category.trim()
                    val trimmedImageUrl = imageUrl.trim()
                    val calories = caloriesText.trim().toIntOrNull()
                    errorText = when {
                        trimmedName.isEmpty() -> "Nama olahraga wajib diisi."
                        trimmedCategory.isEmpty() -> "Kategori wajib diisi."
                        calories == null || calories !in 1..50 ->
                            "Kalori per menit harus antara 1 - 50 kkal."
                        trimmedImageUrl.isNotEmpty() &&
                            !trimmedImageUrl.startsWith("https://", ignoreCase = true) &&
                            !trimmedImageUrl.startsWith("http://", ignoreCase = true) ->
                            "URL gambar harus diawali dengan https:// atau http://."
                        else -> null
                    }
                    if (errorText == null && calories != null) {
                        onSave(
                            SportItem(
                                id = initial?.id.orEmpty(),
                                name = trimmedName,
                                category = trimmedCategory,
                                caloriesPerMinute = calories,
                                description = description.trim(),
                                isOutdoor = isOutdoor,
                                imageUrl = trimmedImageUrl,
                                createdAt = initial?.createdAt ?: 0L
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(text = "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Batal", color = extendedColors.textSecondary)
            }
        }
    )
}

@Composable
private fun WarmUpFormDialog(
    initial: WarmUpItem?,
    onDismiss: () -> Unit,
    onSave: (WarmUpItem) -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var sportCategory by remember { mutableStateOf(initial?.sportCategory.orEmpty()) }
    var durationText by remember { mutableStateOf((initial?.durationSeconds ?: 60).toString()) }
    var difficulty by remember { mutableStateOf(initial?.difficulty ?: "Pemula") }
    var instructions by remember { mutableStateOf(initial?.instructions.orEmpty()) }
    var videoUrl by remember { mutableStateOf(initial?.videoUrl.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val fieldShape = RoundedCornerShape(12.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial == null) "Tambah Pemanasan" else "Edit Pemanasan",
                style = MaterialTheme.typography.titleLarge,
                color = extendedColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.heartRateRose
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = { Text("Judul Gerakan") },
                    placeholder = { Text("Contoh: Dynamic Leg Swings") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sportCategory,
                    onValueChange = { sportCategory = it; errorText = null },
                    label = { Text("Untuk Olahraga") },
                    placeholder = { Text("Contoh: Lari, Futsal, Umum") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it; errorText = null },
                        label = { Text("Durasi (detik)") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = difficulty,
                        onValueChange = { difficulty = it; errorText = null },
                        label = { Text("Level") },
                        placeholder = { Text("Pemula / Menengah") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it; errorText = null },
                    label = { Text("Panduan Gerakan") },
                    minLines = 2,
                    maxLines = 4,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = { videoUrl = it },
                    label = { Text("URL Video (Opsional)") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val trimmedCategory = sportCategory.trim()
                    val durationSec = durationText.trim().toIntOrNull()
                    errorText = when {
                        trimmedTitle.isEmpty() -> "Judul pemanasan wajib diisi."
                        trimmedCategory.isEmpty() -> "Kategori olahraga wajib diisi."
                        durationSec == null || durationSec !in 10..1800 ->
                            "Durasi harus antara 10 - 1800 detik."
                        else -> null
                    }
                    if (errorText == null && durationSec != null) {
                        onSave(
                            WarmUpItem(
                                id = initial?.id.orEmpty(),
                                title = trimmedTitle,
                                sportCategory = trimmedCategory,
                                durationSeconds = durationSec,
                                difficulty = difficulty.trim().ifBlank { "Pemula" },
                                instructions = instructions.trim(),
                                videoUrl = videoUrl.trim(),
                                createdAt = initial?.createdAt ?: 0L
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(text = "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Batal", color = extendedColors.textSecondary)
            }
        }
    )
}

@Composable
private fun ShopProductFormDialog(
    initial: ShopProduct?,
    onDismiss: () -> Unit,
    onSave: (ShopProduct) -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category.orEmpty()) }
    var priceText by remember { mutableStateOf((initial?.price ?: 250_000L).toString()) }
    var storeName by remember { mutableStateOf(initial?.storeName.orEmpty()) }
    var affiliateUrl by remember { mutableStateOf(initial?.affiliateUrl.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val fieldShape = RoundedCornerShape(12.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial == null) "Tambah Produk Toko" else "Edit Produk Toko",
                style = MaterialTheme.typography.titleLarge,
                color = extendedColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.heartRateRose
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Nama Produk") },
                    placeholder = { Text("Contoh: Sepatu Lari Ultra Light") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it; errorText = null },
                        label = { Text("Kategori") },
                        placeholder = { Text("Sepatu, Raket") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errorText = null },
                        label = { Text("Harga (Rp)") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it; errorText = null },
                    label = { Text("Nama Toko") },
                    placeholder = { Text("Contoh: AktivSport Official") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = affiliateUrl,
                    onValueChange = { affiliateUrl = it; errorText = null },
                    label = { Text("URL Tautan Toko") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("URL Gambar (Opsional)") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Produk") },
                    minLines = 2,
                    maxLines = 4,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedCategory = category.trim()
                    val trimmedStore = storeName.trim()
                    val price = priceText.trim().toLongOrNull()
                    errorText = when {
                        trimmedName.isEmpty() -> "Nama produk wajib diisi."
                        trimmedCategory.isEmpty() -> "Kategori produk wajib diisi."
                        price == null || price <= 0L -> "Harga produk harus lebih dari Rp 0."
                        trimmedStore.isEmpty() -> "Nama toko wajib diisi."
                        else -> null
                    }
                    if (errorText == null && price != null) {
                        onSave(
                            ShopProduct(
                                id = initial?.id.orEmpty(),
                                name = trimmedName,
                                category = trimmedCategory,
                                price = price,
                                imageUrl = imageUrl.trim(),
                                storeName = trimmedStore,
                                affiliateUrl = affiliateUrl.trim(),
                                description = description.trim(),
                                createdAt = initial?.createdAt ?: 0L
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(text = "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Batal", color = extendedColors.textSecondary)
            }
        }
    )
}

@Composable
private fun VenueAdminCard(
    item: AdminVenue,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val formattedCoords = remember(item.latitude, item.longitude) {
        String.format(Locale.US, "%.5f, %.5f", item.latitude, item.longitude)
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = extendedColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminChipBadge(text = item.category.displayName, isAccent = true)
                    if (item.sportType.isNotBlank() &&
                        !item.sportType.equals(item.category.displayName, ignoreCase = true)
                    ) {
                        AdminChipBadge(text = item.sportType, isAccent = false)
                    }
                }

                if (item.address.isNotBlank()) {
                    Text(
                        text = item.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = extendedColors.accentTeal,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formattedCoords,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = extendedColors.textSecondary
                    )
                }

                if (item.isOpenHint.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = extendedColors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = item.isOpenHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AdminItemActions(onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun VenueFormDialog(
    initial: AdminVenue?,
    onDismiss: () -> Unit,
    onSave: (AdminVenue) -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val selectableCategories = remember {
        VenueCategory.entries.filter { it != VenueCategory.ALL }
    }

    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var selectedCategory by remember {
        mutableStateOf(
            initial?.category?.takeIf { it != VenueCategory.ALL } ?: VenueCategory.FUTSAL
        )
    }
    var sportType by remember {
        mutableStateOf(
            initial?.sportType?.ifBlank { selectedCategory.displayName }
                ?: selectedCategory.displayName
        )
    }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var quickCoords by remember { mutableStateOf("") }
    var quickCoordsNotice by remember { mutableStateOf<String?>(null) }
    var latitudeText by remember {
        mutableStateOf(
            initial?.let { String.format(Locale.US, "%.6f", it.latitude) }.orEmpty()
        )
    }
    var longitudeText by remember {
        mutableStateOf(
            initial?.let { String.format(Locale.US, "%.6f", it.longitude) }.orEmpty()
        )
    }
    var isOpenHint by remember {
        mutableStateOf(initial?.isOpenHint?.ifBlank { "Buka 07.00 - 23.00" } ?: "Buka 07.00 - 23.00")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val fieldShape = RoundedCornerShape(12.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extendedColors.accentTeal,
        focusedLabelColor = extendedColors.accentTeal,
        unfocusedBorderColor = extendedColors.glassBorder
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial == null) "Tambah Lapangan" else "Edit Lapangan",
                style = MaterialTheme.typography.titleLarge,
                color = extendedColors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.heartRateRose
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Nama Lapangan") },
                    placeholder = { Text("Contoh: Queen Futsal Katamso") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kategori Lapangan",
                        style = MaterialTheme.typography.labelMedium,
                        color = extendedColors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectableCategories.forEach { category ->
                            val selected = category == selectedCategory
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val previousDefault = selectedCategory.displayName
                                    selectedCategory = category
                                    if (sportType.isBlank() || sportType == previousDefault) {
                                        sportType = category.displayName
                                    }
                                    errorText = null
                                },
                                label = {
                                    Text(
                                        text = category.displayName,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = extendedColors.accentTealContainer,
                                    selectedLabelColor = extendedColors.accentTeal
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = sportType,
                    onValueChange = { sportType = it },
                    label = { Text("Jenis Olahraga") },
                    placeholder = { Text("Contoh: Futsal, Mini Soccer, Badminton") },
                    singleLine = true,
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorText = null },
                    label = { Text("Alamat Lengkap") },
                    placeholder = { Text("Jl. ..., Kecamatan, Kota") },
                    minLines = 2,
                    maxLines = 3,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = quickCoords,
                    onValueChange = { input ->
                        quickCoords = input
                        errorText = null
                        val parsed = VenueCoordinateParser.parseLatLng(input)
                        if (parsed != null) {
                            latitudeText = String.format(Locale.US, "%.6f", parsed.first)
                            longitudeText = String.format(Locale.US, "%.6f", parsed.second)
                            quickCoordsNotice = "Koordinat terisi otomatis dari Google Maps."
                        } else {
                            quickCoordsNotice = null
                        }
                    },
                    label = { Text("Tempel Cepat (lat, lng)") },
                    placeholder = { Text("-6.208800, 106.845600") },
                    supportingText = {
                        Text(
                            text = quickCoordsNotice
                                ?: "Salin koordinat dari Google Maps lalu tempel di sini.",
                            color = if (quickCoordsNotice != null) {
                                extendedColors.accentTeal
                            } else {
                                extendedColors.textSecondary
                            }
                        )
                    },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = latitudeText,
                        onValueChange = { input ->
                            errorText = null
                            val parsedPair = if (',' in input) {
                                VenueCoordinateParser.parseLatLng(input)
                            } else {
                                null
                            }
                            if (parsedPair != null) {
                                latitudeText = String.format(Locale.US, "%.6f", parsedPair.first)
                                longitudeText = String.format(Locale.US, "%.6f", parsedPair.second)
                                quickCoordsNotice = "Koordinat terisi otomatis."
                            } else {
                                latitudeText = input
                            }
                        },
                        label = { Text("Latitude") },
                        placeholder = { Text("-6.2088") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = longitudeText,
                        onValueChange = { longitudeText = it; errorText = null },
                        label = { Text("Longitude") },
                        placeholder = { Text("106.8456") },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = isOpenHint,
                    onValueChange = { isOpenHint = it },
                    label = { Text("Jam Operasional") },
                    placeholder = { Text("Contoh: Buka 07.00 - 23.00") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedAddress = address.trim()
                    val lat = latitudeText.trim().replace(',', '.').toDoubleOrNull()
                    val lon = longitudeText.trim().replace(',', '.').toDoubleOrNull()

                    errorText = when {
                        trimmedName.isEmpty() -> "Nama lapangan wajib diisi."
                        trimmedAddress.isEmpty() -> "Alamat lapangan wajib diisi."
                        lat == null || !lat.isFinite() || lat !in -90.0..90.0 ->
                            "Latitude tidak valid (harus antara -90 sampai 90)."
                        lon == null || !lon.isFinite() || lon !in -180.0..180.0 ->
                            "Longitude tidak valid (harus antara -180 sampai 180)."
                        else -> null
                    }
                    if (errorText == null && lat != null && lon != null) {
                        onSave(
                            AdminVenue(
                                id = initial?.id.orEmpty(),
                                name = trimmedName,
                                category = selectedCategory,
                                latitude = lat,
                                longitude = lon,
                                address = trimmedAddress,
                                sportType = sportType.trim().ifBlank { selectedCategory.displayName },
                                isOpenHint = isOpenHint.trim()
                                    .ifBlank { "Jam operasional mengikuti lokasi" },
                                createdAt = initial?.createdAt ?: 0L
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(text = "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Batal", color = extendedColors.textSecondary)
            }
        }
    )
}

@Preview(
    name = "AdminDashboardScreen - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun AdminDashboardScreenLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AdminDashboardContent(
                uiState = AdminUiState(
                    selectedTab = AdminTab.VENUES,
                    isLoadingVenues = false,
                    venues = listOf(
                        AdminVenue(
                            id = "v1",
                            name = "Arena Futsal Nusantara",
                            category = VenueCategory.FUTSAL,
                            latitude = -6.20512,
                            longitude = 106.84123,
                            address = "Jl. Sudirman Kav. 18, Jakarta Pusat",
                            sportType = "Futsal",
                            isOpenHint = "Buka 07.00 - 23.00"
                        )
                    )
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onSelectTab = {},
                onRetryTab = {},
                onSaveSport = {},
                onDeleteSport = {},
                onSaveWarmUp = {},
                onDeleteWarmUp = {},
                onSaveShopProduct = {},
                onDeleteShopProduct = {},
                onSaveVenue = {},
                onDeleteVenue = {}
            )
        }
    }
}

@Preview(
    name = "AdminDashboardScreen - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun AdminDashboardScreenDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AdminDashboardContent(
                uiState = AdminUiState(
                    selectedTab = AdminTab.SHOP,
                    isLoadingShop = false,
                    shopProducts = listOf(
                        ShopProduct(
                            id = "p1",
                            name = "Sepatu Lari AeroStride Pro",
                            category = "Sepatu",
                            price = 899_000L,
                            storeName = "AktivSport Official",
                            description = "Bantalan responsif dan ringan untuk lari jarak menengah."
                        )
                    )
                ),
                snackbarHostState = remember { SnackbarHostState() },
                onNavigateBack = {},
                onSelectTab = {},
                onRetryTab = {},
                onSaveSport = {},
                onDeleteSport = {},
                onSaveWarmUp = {},
                onDeleteWarmUp = {},
                onSaveShopProduct = {},
                onDeleteShopProduct = {},
                onSaveVenue = {},
                onDeleteVenue = {}
            )
        }
    }
}
