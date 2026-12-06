package sh.kakarot.trenchr

import android.app.Application
import android.net.Uri
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.SeekerSignInPayload
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import java.util.UUID
import kotlin.math.roundToLong
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import sh.kakarot.trenchr.data.AlertStore
import sh.kakarot.trenchr.data.TrenchrApiClient
import sh.kakarot.trenchr.domain.AlertEvaluator
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.domain.ShareExtractor
import sh.kakarot.trenchr.domain.SwapQuote
import sh.kakarot.trenchr.domain.TokenDetail
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio
import sh.kakarot.trenchr.domain.WidgetWatchSnapshot
import sh.kakarot.trenchr.util.Haptics
import sh.kakarot.trenchr.util.SilentOcrEngine
import sh.kakarot.trenchr.widget.TrenchrWatchWidget
import sh.kakarot.trenchr.worker.AlertCheckWorker
import sh.kakarot.trenchr.worker.NotificationHelper

enum class TrenchrTab(val label: String) {
    MARKETS("Markets"),
    ALERTS("Alerts"),
    WALLET("Wallet"),
}

data class TrenchrUiState(
    val activeNavTab: TrenchrTab = TrenchrTab.MARKETS,
    val activeMarketTab: MarketTab = MarketTab.TRENDING,
    val marketTokens: List<MarketToken> = emptyList(),
    val isLoadingMarkets: Boolean = false,
    val marketsError: String? = null,
    val searchQuery: String = "",
    val searchResults: List<MarketToken> = emptyList(),
    val isSearching: Boolean = false,
    // Token Detail
    val showTokenDetail: Boolean = false,
    val activeTokenQuery: String? = null,
    val activeTokenDetail: TokenDetail? = null,
    val selectedChartRange: ChartRange = ChartRange.H24,
    val isLoadingDetail: Boolean = false,
    val detailError: String? = null,
    val pinnedWidgetMint: String? = null,
    // Swap Sheet
    val showSwapSheet: Boolean = false,
    val swapSolAmount: String = "0.5",
    val swapSlippageBps: Int = 50,
    val swapQuote: SwapQuote? = null,
    val isQuotingSwap: Boolean = false,
    val isSubmittingSwap: Boolean = false,
    val swapStatus: String? = null,
    val swapError: String? = null,
    // Alerts
    val showAlertSheet: Boolean = false,
    val alerts: List<PriceAlert> = emptyList(),
    val isCheckingAlerts: Boolean = false,
    val alertsNotice: String? = null,
    // Wallet
    val walletAddress: String? = null,
    val skrDomain: String? = null,
    val hasSgt: Boolean = false,
    val cluster: String = "mainnet",
    val walletPortfolio: WalletPortfolio? = null,
    val isWalletBusy: Boolean = false,
    val isLoadingPortfolio: Boolean = false,
    val walletNotice: String? = null,
    val walletError: String? = null,
)

class TrenchrViewModel(application: Application) : AndroidViewModel(application) {
    val dialogs = SeekerConnectDialogState()

    private val api = TrenchrApiClient()
    private val alertStore = AlertStore(application)

    private var seekerConnect = buildSeekerConnect("mainnet")

    private val _uiState = MutableStateFlow(
        TrenchrUiState(
            alerts = alertStore.loadAlerts(),
            pinnedWidgetMint = alertStore.loadWidgetSnapshot()?.mint,
        )
    )
    val uiState: StateFlow<TrenchrUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var quoteJob: Job? = null
    private var detailJob: Job? = null
    private var authCollectorJob: Job? = null

    init {
        NotificationHelper.ensureChannel(application)
        AlertCheckWorker.schedulePeriodic(application)
        observeWalletAuth()
        viewModelScope.launch { seekerConnect.restore() }
        loadMarkets(MarketTab.TRENDING)
    }

    private fun buildSeekerConnect(cluster: String): SeekerConnect<ComponentActivity> {
        val app = getApplication<Application>()
        return SeekerConnect(
            SeekerConnectConfig(
                identity = DappIdentity(
                    name = "Trenchr",
                    uri = BuildConfig.PROXY_BASE_URL,
                    icon = "icon.png",
                ),
                chain = if (cluster == "devnet") "solana:devnet" else "solana:mainnet",
            ),
            MwaSeekerLink(app),
            SharedPreferencesAuthorizationCache(app),
            dialogs,
        )
    }

    private fun observeWalletAuth() {
        authCollectorJob?.cancel()
        authCollectorJob = seekerConnect.authorization
            .onEach { auth ->
                val addr = auth?.accounts?.firstOrNull()?.address
                _uiState.update { it.copy(walletAddress = addr) }
                if (addr != null) {
                    refreshPortfolio(addr)
                } else {
                    _uiState.update {
                        it.copy(
                            walletPortfolio = null,
                            skrDomain = null,
                            hasSgt = false,
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun selectNavTab(tab: TrenchrTab) {
        _uiState.update { it.copy(activeNavTab = tab) }
        if (tab == TrenchrTab.WALLET) {
            _uiState.value.walletAddress?.let { refreshPortfolio(it) }
        }
    }

    fun selectMarketTab(tab: MarketTab) {
        _uiState.update { it.copy(activeMarketTab = tab) }
        loadMarkets(tab)
    }

    fun refreshMarkets() {
        loadMarkets(_uiState.value.activeMarketTab)
    }

    private fun loadMarkets(tab: MarketTab) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMarkets = true, marketsError = null) }
            runCatching { api.fetchMarkets(tab) }
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            marketTokens = list,
                            isLoadingMarkets = false,
                            marketsError = null,
                        )
                    }
                    // Seed home-screen widget with top trending runner if none pinned yet
                    if (alertStore.loadWidgetSnapshot() == null && list.isNotEmpty()) {
                        pinTokenToWidget(list.first(), silent = true)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingMarkets = false,
                            marketsError = err.message ?: "Failed to load Solana markets",
                        )
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(320)
            executeSearch(query)
        }
    }

    fun submitSearch() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch { executeSearch(q) }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), isSearching = false) }
    }

    private suspend fun executeSearch(query: String) {
        _uiState.update { it.copy(isSearching = true) }
        runCatching { api.searchTokens(query) }
            .onSuccess { list ->
                _uiState.update { it.copy(searchResults = list, isSearching = false) }
            }
            .onFailure {
                _uiState.update { it.copy(isSearching = false) }
            }
    }

    fun openToken(token: MarketToken) {
        _uiState.update {
            it.copy(
                showTokenDetail = true,
                activeTokenQuery = token.mint,
                activeTokenDetail = TokenDetail(
                    token = token,
                    range = it.selectedChartRange,
                    candles = emptyList(),
                    top10HolderPct = null,
                    topHolders = emptyList(),
                    holderCount = null,
                    holderDelta7dPct = null,
                    topTraders = emptyList(),
                    recentWhaleTrades = emptyList(),
                    insights = emptyList(),
                    gtScore = null,
                    updatedAt = "",
                ),
                detailError = null,
                showSwapSheet = false,
                showAlertSheet = false,
            )
        }
        fetchTokenDetail(token.mint, _uiState.value.selectedChartRange)
    }

    fun openTokenByQuery(query: String, openSwapImmediately: Boolean = false) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return
        _uiState.update {
            it.copy(
                showTokenDetail = true,
                activeTokenQuery = cleaned,
                activeTokenDetail = null,
                detailError = null,
                showSwapSheet = false,
                showAlertSheet = false,
            )
        }
        fetchTokenDetail(cleaned, _uiState.value.selectedChartRange, openSwapAfterLoad = openSwapImmediately)
    }

    fun openHolding(holding: WalletHolding) {
        openTokenByQuery(holding.mint)
    }

    /** Silent Android Share-Sheet / gallery image scan -> drops directly onto Token Detail. */
    fun handleSharedImageUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    showTokenDetail = true,
                    activeTokenDetail = null,
                    isLoadingDetail = true,
                    detailError = null,
                )
            }
            val extracted = runCatching {
                SilentOcrEngine.extractTokenQueryFromUri(getApplication(), uri)
            }.getOrNull()

            if (extracted.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isLoadingDetail = false,
                        detailError = "No Solana token or contract address found in image.",
                    )
                }
            } else {
                openTokenByQuery(extracted)
            }
        }
    }

    /** Silent Android Share-Sheet text / link handler -> drops directly onto Token Detail. */
    fun handleSharedText(rawText: String) {
        val extracted = ShareExtractor.extractTokenQuery(rawText)
        if (!extracted.isNullOrBlank()) {
            openTokenByQuery(extracted)
        } else {
            _uiState.update {
                it.copy(
                    activeNavTab = TrenchrTab.MARKETS,
                    searchQuery = rawText.take(48),
                )
            }
            submitSearch()
        }
    }

    fun closeTokenDetail() {
        detailJob?.cancel()
        quoteJob?.cancel()
        _uiState.update {
            it.copy(
                showTokenDetail = false,
                showSwapSheet = false,
                showAlertSheet = false,
                swapQuote = null,
                swapStatus = null,
                swapError = null,
            )
        }
    }

    fun selectChartRange(range: ChartRange) {
        _uiState.update { it.copy(selectedChartRange = range) }
        val query = _uiState.value.activeTokenDetail?.token?.mint
            ?: _uiState.value.activeTokenQuery
            ?: return
        fetchTokenDetail(query, range)
    }

    private fun fetchTokenDetail(
        query: String,
        range: ChartRange,
        openSwapAfterLoad: Boolean = false,
    ) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true, detailError = null) }
            runCatching { api.fetchTokenDetail(query, range) }
                .onSuccess { detail ->
                    _uiState.update {
                        it.copy(
                            activeTokenQuery = detail.token.mint,
                            activeTokenDetail = detail,
                            isLoadingDetail = false,
                            detailError = null,
                        )
                    }
                    if (openSwapAfterLoad) {
                        openSwapSheet()
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            detailError = err.message ?: "Unable to load token data",
                        )
                    }
                }
        }
    }

    fun togglePinWidget() {
        val token = _uiState.value.activeTokenDetail?.token ?: return
        pinTokenToWidget(token, silent = false)
    }

    private fun pinTokenToWidget(token: MarketToken, silent: Boolean) {
        val app = getApplication<Application>()
        alertStore.saveWidgetSnapshot(
            WidgetWatchSnapshot(
                mint = token.mint,
                symbol = token.symbol,
                name = token.name,
                priceUsd = token.priceUsd,
                priceChange24h = token.priceChange24h,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
        _uiState.update { it.copy(pinnedWidgetMint = token.mint) }
        if (!silent) Haptics.confirm(app)
        viewModelScope.launch {
            runCatching { TrenchrWatchWidget().updateAll(app) }
        }
    }

    // ---- Swap Sheet & Jupiter v1 + MWA Execution ----

    fun openSwapSheet() {
        val isBuyingSol = _uiState.value.activeTokenDetail?.token?.mint == SOL_MINT
        _uiState.update {
            it.copy(
                showSwapSheet = true,
                swapSolAmount = if (isBuyingSol) "50" else "0.5",
                swapStatus = null,
                swapError = null,
            )
        }
        requestSwapQuote()
    }

    fun dismissSwapSheet() {
        quoteJob?.cancel()
        _uiState.update {
            it.copy(
                showSwapSheet = false,
                swapStatus = null,
                swapError = null,
            )
        }
    }

    fun onSwapSolAmountChange(amount: String) {
        _uiState.update { it.copy(swapSolAmount = amount, swapError = null, swapStatus = null) }
        requestSwapQuote()
    }

    fun onSelectSlippage(bps: Int) {
        _uiState.update { it.copy(swapSlippageBps = bps) }
        requestSwapQuote()
    }

    private fun requestSwapQuote() {
        val token = _uiState.value.activeTokenDetail?.token ?: return
        val solAmount = _uiState.value.swapSolAmount.toDoubleOrNull()
        quoteJob?.cancel()
        if (solAmount == null || solAmount <= 0.0) {
            _uiState.update { it.copy(swapQuote = null, isQuotingSwap = false) }
            return
        }
        val lamports = (solAmount * 1_000_000_000.0).roundToLong().coerceAtLeast(1L)
        val inputMint = if (token.mint == SOL_MINT) USDC_MINT else SOL_MINT
        val amountUnits = if (inputMint == USDC_MINT) {
            (solAmount * 1_000_000.0).roundToLong().toString()
        } else {
            lamports.toString()
        }
        val slippage = _uiState.value.swapSlippageBps

        quoteJob = viewModelScope.launch {
            delay(250)
            _uiState.update { it.copy(isQuotingSwap = true, swapError = null) }
            runCatching {
                api.fetchSwapQuote(
                    inputMint = inputMint,
                    outputMint = token.mint,
                    amountBaseUnits = amountUnits,
                    slippageBps = slippage,
                )
            }.onSuccess { quote ->
                _uiState.update { it.copy(swapQuote = quote, isQuotingSwap = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        swapQuote = null,
                        isQuotingSwap = false,
                        swapError = err.message ?: "Quote unavailable",
                    )
                }
            }
        }
    }

    fun executeSwap(host: ComponentActivity) = host.lifecycleScope.launch {
        val quote = _uiState.value.swapQuote ?: return@launch
        _uiState.update {
            it.copy(
                isSubmittingSwap = true,
                swapError = null,
                swapStatus = "Preparing swap transaction...",
            )
        }
        try {
            val auth = seekerConnect.authorization.value ?: seekerConnect.connect(host)
            val payer = auth.accounts.firstOrNull()?.address
                ?: throw IllegalStateException("No wallet authorized")

            val swapTxBase64 = api.buildSwapTransaction(
                rawQuoteJson = quote.rawQuoteJson,
                userPublicKey = payer,
            )
            val txBytes = Base64.decode(swapTxBase64, Base64.DEFAULT)

            _uiState.update { it.copy(swapStatus = "Approve swap in wallet...") }
            val sigBytes = seekerConnect.signAndSendTransactions(host, listOf(txBytes)).single()
            val sigBase58 = Base58.encodeToString(sigBytes)

            Haptics.confirm(getApplication())
            _uiState.update {
                it.copy(
                    isSubmittingSwap = false,
                    swapStatus = "Swap sent: ${sigBase58.take(8)}...${sigBase58.takeLast(6)}",
                    swapError = null,
                )
            }
            refreshPortfolio(payer)
        } catch (e: SeekerConnectException) {
            val msg = if (e.code.name == "CANCELLED") null else "Wallet approval failed (${e.code})"
            _uiState.update {
                it.copy(
                    isSubmittingSwap = false,
                    swapStatus = null,
                    swapError = msg,
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isSubmittingSwap = false,
                    swapStatus = null,
                    swapError = e.message ?: "Swap failed",
                )
            }
        }
    }

    // ---- Alerts & WorkManager ----

    fun openAlertSheet() {
        _uiState.update { it.copy(showAlertSheet = true) }
    }

    fun dismissAlertSheet() {
        _uiState.update { it.copy(showAlertSheet = false) }
    }

    fun saveAlert(type: AlertType, targetValue: Double) {
        val token = _uiState.value.activeTokenDetail?.token ?: return
        val alert = PriceAlert(
            id = UUID.randomUUID().toString(),
            mint = token.mint,
            symbol = token.symbol,
            name = token.name,
            imageUrl = token.imageUrl,
            type = type,
            targetValue = targetValue,
            baselineValue = if (type == AlertType.LIQUIDITY_DROP) token.liquidityUsd else token.priceUsd,
        )
        val updated = listOf(alert) + _uiState.value.alerts
        alertStore.saveAlerts(updated)
        pinTokenToWidget(token, silent = true)
        Haptics.confirm(getApplication())
        AlertCheckWorker.schedulePeriodic(getApplication())
        _uiState.update {
            it.copy(
                alerts = updated,
                showAlertSheet = false,
                alertsNotice = "Alert saved for ${token.symbol}",
            )
        }
    }

    fun deleteAlert(id: String) {
        val updated = _uiState.value.alerts.filterNot { it.id == id }
        alertStore.saveAlerts(updated)
        _uiState.update { it.copy(alerts = updated) }
    }

    fun checkAlertsNow() {
        val current = _uiState.value.alerts
        val activeMints = current.filter { it.enabled && it.triggeredAt == null }.map { it.mint }.distinct()
        if (activeMints.isEmpty()) {
            _uiState.update { it.copy(alertsNotice = "All alerts are up to date") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAlerts = true, alertsNotice = null) }
            runCatching { api.checkAlertSnapshots(activeMints) }
                .onSuccess { snapshots ->
                    val triggered = AlertEvaluator.evaluate(current, snapshots)
                    if (triggered.isNotEmpty()) {
                        val hitIds = triggered.map { it.alert.id }.toSet()
                        val now = System.currentTimeMillis()
                        val updated = current.map { a ->
                            if (a.id in hitIds) a.copy(triggeredAt = now) else a
                        }
                        alertStore.saveAlerts(updated)
                        val app = getApplication<Application>()
                        for (ev in triggered) {
                            NotificationHelper.showAlertNotification(
                                context = app,
                                notificationId = ev.alert.id.hashCode(),
                                mint = ev.alert.mint,
                                title = ev.title,
                                body = ev.body,
                            )
                        }
                        Haptics.confirm(app)
                        _uiState.update {
                            it.copy(
                                alerts = updated,
                                isCheckingAlerts = false,
                                alertsNotice = "${triggered.size} alert triggered",
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isCheckingAlerts = false,
                                alertsNotice = "Checked ${activeMints.size} tokens against live prices",
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingAlerts = false,
                            alertsNotice = err.message ?: "Alert check failed",
                        )
                    }
                }
        }
    }

    // ---- Wallet, Portfolio PnL, .skr & Seeker Genesis Token ----

    fun connectWallet(host: ComponentActivity) = host.lifecycleScope.launch {
        _uiState.update { it.copy(isWalletBusy = true, walletError = null, walletNotice = null) }
        try {
            seekerConnect.connect(host)
        } catch (e: SeekerConnectException) {
            if (e.code.name != "CANCELLED") {
                _uiState.update { it.copy(walletError = "Wallet connection failed (${e.code})") }
            }
        } finally {
            _uiState.update { it.copy(isWalletBusy = false) }
        }
    }

    fun disconnectWallet() = viewModelScope.launch {
        seekerConnect.disconnect()
        _uiState.update {
            it.copy(
                walletAddress = null,
                walletPortfolio = null,
                skrDomain = null,
                hasSgt = false,
                walletNotice = null,
                walletError = null,
            )
        }
    }

    fun selectCluster(cluster: String) {
        if (cluster == _uiState.value.cluster) return
        _uiState.update { it.copy(cluster = cluster) }
        seekerConnect = buildSeekerConnect(cluster)
        observeWalletAuth()
        viewModelScope.launch { seekerConnect.restore() }
    }

    fun refreshCurrentPortfolio() {
        val addr = _uiState.value.walletAddress ?: return
        refreshPortfolio(addr)
    }

    private fun refreshPortfolio(address: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPortfolio = true, walletError = null) }
            runCatching { api.fetchWalletPortfolio(address) }
                .onSuccess { p ->
                    _uiState.update {
                        it.copy(
                            walletPortfolio = p,
                            skrDomain = p.skrDomain ?: it.skrDomain,
                            hasSgt = p.hasSgt || it.hasSgt,
                            isLoadingPortfolio = false,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingPortfolio = false,
                            walletError = err.message ?: "Could not load portfolio",
                        )
                    }
                }
        }
    }

    fun verifySeeker(host: ComponentActivity) = host.lifecycleScope.launch {
        _uiState.update { it.copy(isWalletBusy = true, walletError = null, walletNotice = null) }
        try {
            val challenge = api.requestSiwsChallenge()
            val payload = SeekerSignInPayload(
                domain = challenge.domain,
                statement = challenge.statement,
                uri = challenge.uri,
                version = challenge.version,
                chainId = challenge.chainId,
                nonce = challenge.nonce,
                issuedAt = challenge.issuedAt,
                expirationTime = challenge.expirationTime,
            )
            val signed = seekerConnect.signIn(host, payload)
            val result = api.verifySiwsAndSgt(
                address = signed.address,
                nonce = challenge.nonce,
                token = challenge.token,
                signature = signed.signature,
                signedMessage = signed.signedMessage,
            )
            Haptics.confirm(getApplication())
            _uiState.update {
                it.copy(
                    walletAddress = signed.address,
                    skrDomain = result.skrDomain ?: it.skrDomain,
                    hasSgt = result.hasSgt,
                    walletNotice = if (result.hasSgt) {
                        "Seeker Genesis Token verified"
                    } else {
                        "Wallet verified"
                    },
                )
            }
            refreshPortfolio(signed.address)
        } catch (e: SeekerConnectException) {
            if (e.code.name != "CANCELLED") {
                _uiState.update { it.copy(walletError = "Verification cancelled (${e.code})") }
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(walletError = e.message ?: "Verification failed") }
        } finally {
            _uiState.update { it.copy(isWalletBusy = false) }
        }
    }

    companion object {
        const val SOL_MINT = "So11111111111111111111111111111111111111112"
        const val USDC_MINT = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    }
}
