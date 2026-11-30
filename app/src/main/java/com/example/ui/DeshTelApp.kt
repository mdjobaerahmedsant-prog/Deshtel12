package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.OfferCategory
import com.example.data.TelecomOffer
import com.example.data.TelecomOperator
import com.example.data.TelecomRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class TelecomTab {
    HOME, RECHARGE, OFFERS, HISTORY, ACCOUNT
}

@Composable
fun AppContent(
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            MainTelecomScaffold(
                currentUserId = uid,
                displayName = user.displayName ?: "DeshTel User",
                email = user.email,
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode,
                onSignedOut = {
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun MainTelecomScaffold(
    currentUserId: String,
    displayName: String,
    email: String?,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TelecomViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TelecomViewModel(
                    repository = TelecomRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName,
                    email = email
                )
            }
        }
    )

    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val savedNumbersState by viewModel.savedNumbersState.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val latestReceipt by viewModel.latestReceipt.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val wallet = (walletState as? UiState.Success)?.data
    val isBn = (wallet?.language ?: "bn") == "bn"
    val strings = remember(isBn) { AppStrings(isBn) }

    var activeTab by remember { mutableStateOf(TelecomTab.HOME) }
    var prefillPhone by remember { mutableStateOf<String?>(null) }
    var prefillOperator by remember { mutableStateOf<TelecomOperator?>(null) }
    var offerFilterOperator by remember { mutableStateOf<TelecomOperator?>(null) }
    var offerFilterCategory by remember { mutableStateOf<OfferCategory?>(null) }

    var showAddMoneySheet by remember { mutableStateOf(false) }
    var selectedOfferForPurchase by remember { mutableStateOf<TelecomOffer?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // BackHandler returns secondary tabs to Home
    BackHandler(enabled = activeTab != TelecomTab.HOME) {
        activeTab = TelecomTab.HOME
    }

    val navItems = remember(strings) {
        listOf(
            NavItem(TelecomTab.HOME, strings.tabHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavItem(TelecomTab.RECHARGE, strings.tabRecharge, Icons.Rounded.PhoneAndroid, Icons.Outlined.PhoneAndroid, "nav_recharge"),
            NavItem(TelecomTab.OFFERS, strings.tabOffers, Icons.Rounded.LocalOffer, Icons.Outlined.LocalOffer, "nav_offers"),
            NavItem(TelecomTab.HISTORY, strings.tabHistory, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_history"),
            NavItem(TelecomTab.ACCOUNT, strings.tabAccount, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, "nav_account")
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        when (activeTab) {
                            TelecomTab.HOME -> HomeScreen(
                                walletState = walletState,
                                transactionsState = transactionsState,
                                savedNumbersState = savedNumbersState,
                                fallbackDisplayName = displayName,
                                isBn = isBn,
                                strings = strings,
                                onToggleLanguage = { viewModel.toggleLanguage(isBn) },
                                onOpenAddMoney = { showAddMoneySheet = true },
                                onGoToRecharge = { phone, op ->
                                    prefillPhone = phone
                                    prefillOperator = op
                                    activeTab = TelecomTab.RECHARGE
                                },
                                onGoToOffers = { op, cat ->
                                    offerFilterOperator = op
                                    offerFilterCategory = cat
                                    activeTab = TelecomTab.OFFERS
                                },
                                onGoToHistory = { activeTab = TelecomTab.HISTORY },
                                onSelectOffer = { offer -> selectedOfferForPurchase = offer },
                                onSelectTransaction = { tx -> viewModel.showReceipt(tx) }
                            )

                            TelecomTab.RECHARGE -> RechargeScreen(
                                walletBalance = wallet?.balance,
                                savedNumbers = (savedNumbersState as? UiState.Success)?.data.orEmpty(),
                                prefillNumber = prefillPhone,
                                prefillOperator = prefillOperator,
                                isBn = isBn,
                                strings = strings,
                                isProcessing = isProcessing,
                                onSubmitRecharge = { phone, op, simType, amt, saveFav, nick ->
                                    viewModel.submitRecharge(phone, op, simType, amt, saveFav, nick, isBn)
                                }
                            )

                            TelecomTab.OFFERS -> OffersScreen(
                                initialOperator = offerFilterOperator,
                                initialCategory = offerFilterCategory,
                                isBn = isBn,
                                strings = strings,
                                onSelectOffer = { offer -> selectedOfferForPurchase = offer }
                            )

                            TelecomTab.HISTORY -> HistoryScreen(
                                transactionsState = transactionsState,
                                isBn = isBn,
                                strings = strings,
                                onSelectTransaction = { tx -> viewModel.showReceipt(tx) }
                            )

                            TelecomTab.ACCOUNT -> AccountScreen(
                                wallet = wallet,
                                fallbackDisplayName = displayName,
                                fallbackEmail = email,
                                savedNumbers = (savedNumbersState as? UiState.Success)?.data.orEmpty(),
                                isBn = isBn,
                                isDarkMode = isDarkMode,
                                strings = strings,
                                onToggleLanguage = { viewModel.toggleLanguage(isBn) },
                                onToggleDarkMode = onToggleDarkMode,
                                onOpenAddMoney = { showAddMoneySheet = true },
                                onAddSavedNumber = { label, phone, op ->
                                    viewModel.saveNumber(label, phone, op, isBn)
                                },
                                onDeleteSavedNumber = { id ->
                                    viewModel.deleteSavedNumber(id, isBn)
                                },
                                onSignOut = {
                                    signOut(credentialManager, scope, onSignedOut)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddMoneySheet) {
        AddMoneySheet(
            isBn = isBn,
            strings = strings,
            isProcessing = isProcessing,
            onDismiss = { showAddMoneySheet = false },
            onConfirm = { amount, source ->
                viewModel.addMoney(amount, source, isBn)
                showAddMoneySheet = false
            }
        )
    }

    val offerToBuy = selectedOfferForPurchase
    if (offerToBuy != null) {
        OfferPurchaseSheet(
            offer = offerToBuy,
            savedNumbers = (savedNumbersState as? UiState.Success)?.data.orEmpty(),
            isBn = isBn,
            strings = strings,
            isProcessing = isProcessing,
            onDismiss = { selectedOfferForPurchase = null },
            onConfirm = { phone, simType ->
                viewModel.buyDriveOffer(offerToBuy, phone, simType, isBn)
                selectedOfferForPurchase = null
            }
        )
    }

    val receipt = latestReceipt
    if (receipt != null) {
        TransactionReceiptDialog(
            transaction = receipt,
            isBn = isBn,
            strings = strings,
            onDismiss = { viewModel.clearReceipt() }
        )
    }

    if (actionError != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearActionError() },
            title = { Text(if (isBn) "সতর্কতা" else "Notice") },
            text = { Text(actionError ?: "") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearActionError() }) {
                    Text(strings.close)
                }
            }
        )
    }
}

private data class NavItem(
    val tab: TelecomTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)
