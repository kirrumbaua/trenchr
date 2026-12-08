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
import com.solanamobile.seekerconnect.WalletAvailability
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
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
import sh.kakarot.trenchr.data.MarketCacheStore
import sh.kakarot.trenchr.data.TrenchrApiClient
import sh.kakarot.trenchr.domain.AlertEvaluator
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.ClipboardCandidate
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.domain.ShareExtractor
import sh.kakarot.trenchr.domain.SwapQuote
import sh.kakarot.trenchr.domain.SwapSide
import sh.kakarot.trenchr.domain.TokenDetail
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio
import sh.kakarot.trenchr.domain.WidgetWatchSnapshot
import sh.kakarot.trenchr.util.Haptics
import sh.kakarot.trenchr.util.SilentOcrEngine
import sh.kakarot.trenchr.util.TrenchrMwaLink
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
    val clipboardCandidate: ClipboardCandidate? = null,
    // Token Detail
    val showTokenDetail: Boolean = false,
    val activeTokenQuery: String? = null,
    val activeTokenDetail: TokenDetail? = null,
    val selectedChartRange: ChartRange = ChartRange.H24,
    val isLoadingDetail: Boolean = false,
    val detailError: String? = null,
    val pinnedWidgetMint: String? = null,
    // Swap Sheet (Full Buy | Sell)
    val showSwapSheet: Boolean = false,
    val swapSide: SwapSide = SwapSide.BUY,
    val swapAmountText: String = "0.5",
    val swapSlippageBps: Int = 50,
    val swapQuote: SwapQuote? = null,
    val isQuotingSwap: Boolean = false,
    val isSubmittingSwap: Boolean = false,
    val swapStatus: String? = null,
    val swapError: String? = null,
    // Smart-Money Trader Wallet X-Ray Sheet
    val xrayWalletAddress: String? = null,
    val xrayPortfolio: WalletPortfolio? = null,
    val isLoadingXRay: Boolean = false,
    val xrayError: String? = null,
    // Live Camera QR + OCR Lens
    val showCameraScanner: Boolean = false,
    // Alerts
    val showAlertSheet: Boolean = false,
    val alerts: List<PriceAlert> = emptyList(),
    val isCheckingAlerts: Boolean = false,
    val alertsNotice: String? = null,
    // Wallet + Zero-Wallet-Wall .skr Watch Mode
    val walletAddress: String? = null,
    val walletAvailability: WalletAvailability = WalletAvailability.NONE,
    val skrDomain: String? = null,
    val hasSgt: Boolean = false,
    val cluster: String = "mainnet",
    val walletPortfolio: WalletPortfolio? = null,
    val isWalletBusy: Boolean = false,
    val isLoadingPortfolio: Boolean = false,
    val walletNotice: String? = null,
    val walletError: String? = null,
    val watchWalletQuery: String = "",
    val watchedPortfolio: WalletPortfolio? = null,
    val isLoadingWatchWallet: Boolean = false,
    val watchWalletError: String? = null,
)

class TrenchrViewModel(application: Application) : AndroidViewModel(application) {
    val dialogs = SeekerConnectDialogState()

    private val api = TrenchrApiClient()
    private val alertStore = AlertStore(application)
    private val marketCache = MarketCacheStore(application)

    // In-memory Stale-While-Revalidate (SWR) caches for 0ms tab/token revisits
    private val memMarkets = ConcurrentHashMap<MarketTab, List<MarketToken>>()
    private val memDetails = ConcurrentHashMap<String, Pair<Long, TokenDetail>>()
    private val memWallets = ConcurrentHashMap<String, Pair<Long, WalletPortfolio>>()
    private var dismissedClipboardMint: String? = null

    private var seekerConnect = buildSeekerConnect("mainnet")

    private val initialTrending = marketCache.loadTab(MarketTab.TRENDING).also {
        if (it.isNotEmpty()) memMarkets[MarketTab.TRENDING] = it
    }

    private val _uiState = MutableStateFlow(
        TrenchrUiState(
            marketTokens = initialTrending,
            alerts = alertStore.loadAlerts(),
            pinnedWidgetMint = alertStore.loadWidgetSnapshot()?.mint,
        )
    )
    val uiState: StateFlow<TrenchrUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var quoteJob: Job? = null
    private var detailJob: Job? = null
    private var xrayJob: Job? = null
    private var authCollectorJob: Job? = null

    init {
        NotificationHelper.ensureChannel(application)
        AlertCheckWorker.schedulePeriodic(application)
        _uiState.update { it.copy(walletAvailability = seekerConnect.walletAvailability()) }
        observeWalletAuth()
        viewModelScope.launch { seekerConnect.restore() }

        // Hydrate cached Volume & Gainers from disk immediately
        viewModelScope.launch(Dispatchers.IO) {
            MarketTab.entries.forEach { tab ->
                if (!memMarkets.containsKey(tab)) {
                    val cached = marketCache.loadTab(tab)
                    if (cached.isNotEmpty()) memMarkets[tab] = cached
                }
            }
        }

        // Load active tab live + speculatively prefetch sibling tabs so switching is 0ms
        loadMarkets(MarketTab.TRENDING)
        prefetchOtherMarketTabs()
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
            TrenchrMwaLink(app),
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

    fun inspectClipboardText(rawText: String?) {
        val candidate = ShareExtractor.extractClipboardMint(rawText) ?: return
        if (candidate.mint == dismissedClipboardMint) return
        if (_uiState.value.activeTokenDetail?.token?.mint == candidate.mint && _uiState.value.showTokenDetail) return
        _uiState.update { it.copy(clipboardCandidate = candidate) }
    }

    fun openClipboardCandidate() {
        val candidate = _uiState.value.clipboardCandidate ?: return
        dismissedClipboardMint = candidate.mint
        _uiState.update { it.copy(clipboardCandidate = null) }
        openTokenByQuery(candidate.mint)
    }

    fun dismissClipboardCandidate() {
        val candidate = _uiState.value.clipboardCandidate
        if (candidate != null) dismissedClipboardMint = candidate.mint
        _uiState.update { it.copy(clipboardCandidate = null) }
    }

    fun selectNavTab(tab: TrenchrTab) {
        _uiState.update { it.copy(activeNavTab = tab) }
        if (tab == TrenchrTab.WALLET) {
            _uiState.value.walletAddress?.let { refreshPortfolio(it) }
        }
    }

    fun selectMarketTab(tab: MarketTab) {
        val cached = memMarkets[tab].orEmpty()
        _uiState.update {
            it.copy(
                activeMarketTab = tab,
                marketTokens = if (cached.isNotEmpty()) cached else it.marketTokens,
            )
        }
        loadMarkets(tab)
    }

    fun refreshMarkets() {
        loadMarkets(_uiState.value.activeMarketTab)
    }

    private fun prefetchOtherMarketTabs() {
        viewModelScope.launch(Dispatchers.IO) {
            delay(500)
            listOf(MarketTab.VOLUME, MarketTab.GAINERS).forEach { tab ->
                launch {
                    runCatching { api.fetchMarkets(tab) }.onSuccess { list ->
                        if (list.isNotEmpty()) {
                            memMarkets[tab] = list
                            marketCache.saveTab(tab, list)
                            if (_uiState.value.activeMarketTab == tab) {
                                _uiState.update { it.copy(marketTokens = list, isLoadingMarkets = false) }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun loadMarkets(tab: MarketTab) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMarkets = true, marketsError = null) }
            runCatching { api.fetchMarkets(tab) }
                .onSuccess { list ->
                    if (list.isNotEmpty()) {
                        memMarkets[tab] = list
                        viewModelScope.launch(Dispatchers.IO) { marketCache.saveTab(tab, list) }
                    }
                    if (_uiState.value.activeMarketTab == tab) {
                        _uiState.update {
                            it.copy(
                                marketTokens = list,
                                isLoadingMarkets = false,
                                marketsError = null,
                            )
                        }
                    }
                    if (alertStore.loadWidgetSnapshot() == null && list.isNotEmpty()) {
                        pinTokenToWidget(list.first(), silent = true)
                    }
                }
                .onFailure { err ->
                    if (_uiState.value.activeMarketTab == tab) {
                        _uiState.update {
                            it.copy(
                                isLoadingMarkets = false,
                                marketsError = if (it.marketTokens.isEmpty()) {
                                    err.message ?: "Failed to load Solana markets"
                                } else {
                                    null
                                },
                            )
                        }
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
            delay(280)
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
        val range = _uiState.value.selectedChartRange
        val cacheKey = "${token.mint}_${range.label}"
        val cachedDetail = memDetails[cacheKey]?.second

        // Instant optimistic navigation: show known token header + cached detail immediately in 0ms
        _uiState.update {
            it.copy(
                showTokenDetail = true,
                activeTokenQuery = token.mint,
                activeTokenDetail = cachedDetail ?: TokenDetail(
                    token = token,
                    range = range,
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
                xrayWalletAddress = null,
            )
        }
        fetchTokenDetail(
            query = token.mint,
            range = range,
            poolHint = token.poolAddress,
        )
    }

    fun openTokenByQuery(
        query: String,
        openSwapSideAfterLoad: SwapSide? = null,
    ) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return
        val range = _uiState.value.selectedChartRange
        val cachedDetail = memDetails["${cleaned}_${range.label}"]?.second

        _uiState.update {
            it.copy(
                showTokenDetail = true,
                activeTokenQuery = cleaned,
                activeTokenDetail = cachedDetail,
                detailError = null,
                showSwapSheet = false,
                showAlertSheet = false,
                xrayWalletAddress = null,
            )
        }
        if (cachedDetail != null && openSwapSideAfterLoad != null) {
            openSwapSheet(openSwapSideAfterLoad)
        }
        fetchTokenDetail(
            query = cleaned,
            range = range,
            poolHint = cachedDetail?.token?.poolAddress,
            openSwapSideAfterLoad = if (cachedDetail == null) openSwapSideAfterLoad else null,
        )
    }

    fun openHolding(holding: WalletHolding) {
        openTokenByQuery(holding.mint)
    }

    fun sellHolding(holding: WalletHolding) {
        openTokenByQuery(holding.mint, openSwapSideAfterLoad = SwapSide.SELL)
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
        xrayJob?.cancel()
        _uiState.update {
            it.copy(
                showTokenDetail = false,
                showSwapSheet = false,
                showAlertSheet = false,
                xrayWalletAddress = null,
                swapQuote = null,
                swapStatus = null,
                swapError = null,
            )
        }
    }

    fun selectChartRange(range: ChartRange) {
        val mint = _uiState.value.activeTokenDetail?.token?.mint
            ?: _uiState.value.activeTokenQuery
            ?: return
        val cached = memDetails["${mint}_${range.label}"]?.second
        _uiState.update {
            it.copy(
                selectedChartRange = range,
                activeTokenDetail = cached ?: it.activeTokenDetail,
            )
        }
        fetchTokenDetail(
            query = mint,
            range = range,
            poolHint = _uiState.value.activeTokenDetail?.token?.poolAddress,
        )
    }

    private fun fetchTokenDetail(
        query: String,
        range: ChartRange,
        poolHint: String? = null,
        openSwapSideAfterLoad: SwapSide? = null,
    ) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true, detailError = null) }
            runCatching { api.fetchTokenDetail(query, range, poolHint) }
                .onSuccess { detail ->
                    memDetails["${detail.token.mint}_${range.label}"] = System.currentTimeMillis() to detail
                    _uiState.update {
                        it.copy(
                            activeTokenQuery = detail.token.mint,
                            activeTokenDetail = detail,
                            isLoadingDetail = false,
                            detailError = null,
                        )
                    }
                    if (openSwapSideAfterLoad != null) {
                        openSwapSheet(openSwapSideAfterLoad)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            detailError = if (it.activeTokenDetail == null) {
                                err.message ?: "Unable to load token data"
                            } else {
                                null
                            },
                        )
                    }
                }
        }
    }

    // ---- Smart-Money Top-Trader Wallet X-Ray ----

    fun inspectTraderWallet(address: String) {
        val cleaned = address.trim()
        if (cleaned.length < 32) return
        val cached = memWallets[cleaned]?.second
        _uiState.update {
            it.copy(
                xrayWalletAddress = cleaned,
                xrayPortfolio = cached,
                isLoadingXRay = true,
                xrayError = null,
            )
        }
        xrayJob?.cancel()
        xrayJob = viewModelScope.launch {
            runCatching { api.fetchWalletPortfolio(cleaned) }
                .onSuccess { portfolio ->
                    memWallets[cleaned] = System.currentTimeMillis() to portfolio
                    _uiState.update {
                        it.copy(
                            xrayPortfolio = portfolio,
                            isLoadingXRay = false,
                            xrayError = null,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingXRay = false,
                            xrayError = err.message ?: "Could not load trader portfolio",
                        )
                    }
                }
        }
    }

    fun dismissTraderXRay() {
        xrayJob?.cancel()
        _uiState.update {
            it.copy(
                xrayWalletAddress = null,
                isLoadingXRay = false,
                xrayError = null,
            )
        }
    }

    fun selectXRayHolding(holding: WalletHolding) {
        dismissTraderXRay()
        openTokenByQuery(holding.mint)
    }

    // ---- Widget Pinning (Optimistic UI) ----

    fun togglePinWidget() {
        val token = _uiState.value.activeTokenDetail?.token ?: return
        pinTokenToWidget(token, silent = false)
    }

    private fun pinTokenToWidget(token: MarketToken, silent: Boolean) {
        val app = getApplication<Application>()
        // Optimistic UI update immediately
        _uiState.update { it.copy(pinnedWidgetMint = token.mint) }
        if (!silent) Haptics.confirm(app)
        viewModelScope.launch(Dispatchers.IO) {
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
            runCatching { TrenchrWatchWidget().updateAll(app) }
        }
    }

    // ---- Full Buy | Sell Swap Sheet & Jupiter v1 + MWA Execution ----

    fun openSwapSheet(side: SwapSide = SwapSide.BUY) {
        val token = _uiState.value.activeTokenDetail?.token
        val defaultAmt = computeDefaultSwapAmount(token, side)
        _uiState.update {
            it.copy(
                showSwapSheet = true,
                swapSide = side,
                swapAmountText = defaultAmt,
                swapQuote = null,
                swapStatus = null,
                swapError = null,
            )
        }
        requestSwapQuote()
    }

    fun selectSwapSide(side: SwapSide) {
        if (side == _uiState.value.swapSide) return
        val token = _uiState.value.activeTokenDetail?.token
        val defaultAmt = computeDefaultSwapAmount(token, side)
        _uiState.update {
            it.copy(
                swapSide = side,
                swapAmountText = defaultAmt,
                swapQuote = null,
                swapStatus = null,
                swapError = null,
            )
        }
        requestSwapQuote()
    }

    private fun computeDefaultSwapAmount(token: MarketToken?, side: SwapSide): String {
        if (token == null) return "0.5"
        if (side == SwapSide.BUY) {
            return if (token.mint == SOL_MINT) "50" else "0.5"
        }
        val held = _uiState.value.walletPortfolio?.holdings?.firstOrNull { it.mint == token.mint }?.balance
        return if (held != null && held > 0.0) {
            val half = held * 0.5
            when {
                half >= 100.0 -> String.format(Locale.US, "%.2f", half)
                half >= 1.0 -> String.format(Locale.US, "%.4f", half)
                else -> String.format(Locale.US, "%.6f", half)
            }
        } else {
            ""
        }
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

    fun onSwapAmountChange(amount: String) {
        _uiState.update { it.copy(swapAmountText = amount, swapError = null, swapStatus = null) }
        requestSwapQuote()
    }

    fun onSelectSlippage(bps: Int) {
        _uiState.update { it.copy(swapSlippageBps = bps) }
        requestSwapQuote()
    }

    private fun requestSwapQuote() {
        val token = _uiState.value.activeTokenDetail?.token ?: return
        val side = _uiState.value.swapSide
        val uiAmount = _uiState.value.swapAmountText.toDoubleOrNull()
        quoteJob?.cancel()
        if (uiAmount == null || uiAmount <= 0.0) {
            _uiState.update { it.copy(swapQuote = null, isQuotingSwap = false) }
            return
        }

        val isSolToken = token.mint == SOL_MINT
        val quoteMint = if (isSolToken) USDC_MINT else SOL_MINT
        val quoteDecimals = if (isSolToken) 6 else 9

        val inputMint = if (side == SwapSide.BUY) quoteMint else token.mint
        val outputMint = if (side == SwapSide.BUY) token.mint else quoteMint
        val inputDecimals = if (side == SwapSide.BUY) quoteDecimals else token.decimals

        val rawUnits = (uiAmount * 10.0.pow(inputDecimals.coerceIn(0, 12).toDouble()))
            .roundToLong()
            .coerceAtLeast(1L)
            .toString()

        val slippage = _uiState.value.swapSlippageBps

        quoteJob = viewModelScope.launch {
            delay(220)
            _uiState.update { it.copy(isQuotingSwap = true, swapError = null) }
            runCatching {
                api.fetchSwapQuote(
                    inputMint = inputMint,
                    outputMint = outputMint,
                    amountBaseUnits = rawUnits,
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

    // ---- 1-Tap AFK Exit Guard + Custom Alerts (Optimistic UI) ----

    fun openAlertSheet() {
        _uiState.update { it.copy(showAlertSheet = true) }
    }

    fun dismissAlertSheet() {
        _uiState.update { it.copy(showAlertSheet = false) }
    }

    fun openCameraScanner() {
        _uiState.update { it.copy(showCameraScanner = true) }
    }

    fun dismissCameraScanner() {
        _uiState.update { it.copy(showCameraScanner = false) }
    }

    fun onCameraScanDetected(rawText: String) {
        _uiState.update { it.copy(showCameraScanner = false) }
        val skr = ShareExtractor.extractSkrDomain(rawText)
        if (skr != null) {
            _uiState.update { it.copy(activeNavTab = TrenchrTab.WALLET, showTokenDetail = false) }
            watchWalletByQuery(skr)
            return
        }
        val query = ShareExtractor.extractTokenQuery(rawText) ?: rawText.trim()
        if (query.isNotBlank()) {
            openTokenByQuery(query)
        }
    }

    fun onWatchWalletQueryChange(query: String) {
        _uiState.update { it.copy(watchWalletQuery = query, watchWalletError = null) }
    }

    fun submitWatchWallet() {
        val q = _uiState.value.watchWalletQuery.trim()
        if (q.isBlank()) return
        watchWalletByQuery(q)
    }

    fun watchWalletByQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return
        _uiState.update {
            it.copy(
                watchWalletQuery = cleaned,
                isLoadingWatchWallet = true,
                watchWalletError = null,
            )
        }
        viewModelScope.launch {
            runCatching { api.fetchWalletPortfolio(cleaned) }
                .onSuccess { p ->
                    memWallets[p.address] = System.currentTimeMillis() to p
                    _uiState.update {
                        it.copy(
                            watchedPortfolio = p,
                            isLoadingWatchWallet = false,
                            watchWalletError = null,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingWatchWallet = false,
                            watchWalletError = err.message ?: "Could not look up wallet or .skr domain",
                        )
                    }
                }
        }
    }

    fun clearWatchedWallet() {
        _uiState.update {
            it.copy(
                watchWalletQuery = "",
                watchedPortfolio = null,
                watchWalletError = null,
                isLoadingWatchWallet = false,
            )
        }
    }

    fun armExitGuard() {
        val token = _uiState.value.activeTokenDetail?.token ?: return
        val bundle = AlertEvaluator.buildExitGuardAlerts(token)
        if (bundle.isEmpty()) return

        val activeCount = _uiState.value.alerts.count { it.enabled && it.triggeredAt == null }
        if (!AlertEvaluator.canAddAlerts(activeCount, bundle.size, _uiState.value.hasSgt)) {
            _uiState.update {
                it.copy(
                    showAlertSheet = false,
                    alertsNotice = "Standard limit is 3 active alerts. Verify Seeker SGT in Wallet for unlimited Exit Guards.",
                )
            }
            Haptics.warning(getApplication())
            return
        }

        // Optimistic UI update immediately
        val updated = bundle + _uiState.value.alerts
        _uiState.update {
            it.copy(
                alerts = updated,
                showAlertSheet = false,
                alertsNotice = "Exit Guard armed for ${token.symbol} (${bundle.size} triggers)",
            )
        }
        Haptics.confirm(getApplication())
        pinTokenToWidget(token, silent = true)
        viewModelScope.launch(Dispatchers.IO) {
            alertStore.saveAlerts(updated)
            AlertCheckWorker.schedulePeriodic(getApplication())
        }
    }

    fun saveAlert(type: AlertType, targetValue: Double) {
        val token = _uiState.value.activeTokenDetail?.token ?: return
        val activeCount = _uiState.value.alerts.count { it.enabled && it.triggeredAt == null }
        if (!AlertEvaluator.canAddAlerts(activeCount, 1, _uiState.value.hasSgt)) {
            _uiState.update {
                it.copy(
                    showAlertSheet = false,
                    alertsNotice = "Standard limit is 3 active alerts. Verify Seeker SGT in Wallet for unlimited alerts.",
                )
            }
            Haptics.warning(getApplication())
            return
        }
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
        _uiState.update {
            it.copy(
                alerts = updated,
                showAlertSheet = false,
                alertsNotice = "Alert saved for ${token.symbol}",
            )
        }
        Haptics.confirm(getApplication())
        pinTokenToWidget(token, silent = true)
        viewModelScope.launch(Dispatchers.IO) {
            alertStore.saveAlerts(updated)
            AlertCheckWorker.schedulePeriodic(getApplication())
        }
    }

    fun deleteAlert(id: String) {
        val updated = _uiState.value.alerts.filterNot { it.id == id }
        _uiState.update { it.copy(alerts = updated) }
        viewModelScope.launch(Dispatchers.IO) { alertStore.saveAlerts(updated) }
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

    fun connectWallet(host: ComponentActivity) {
        if (_uiState.value.isWalletBusy) return
        host.lifecycleScope.launch {
            _uiState.update { it.copy(isWalletBusy = true, walletError = null, walletNotice = null) }
            try {
                seekerConnect.connect(host)
            } catch (e: SeekerConnectException) {
                if (e.code != SeekerConnectException.Code.CANCELLED) {
                    val friendly = when (e.code) {
                        SeekerConnectException.Code.NO_WALLET_FOUND ->
                            "No Solana wallet found. Install Phantom, Solflare, or use Seeker."
                        SeekerConnectException.Code.ASSOCIATION_FAILED ->
                            "Wallet did not respond in time. Try connecting again."
                        else -> "Wallet connection failed (${e.code})"
                    }
                    _uiState.update { it.copy(walletError = friendly) }
                }
            } finally {
                _uiState.update { it.copy(isWalletBusy = false) }
            }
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
            // Android 15 can briefly restrict background DNS for ~300ms while snapping back from a wallet.
            val result = runCatching { api.fetchWalletPortfolio(address) }.recoverCatching {
                delay(900)
                api.fetchWalletPortfolio(address)
            }
            result
                .onSuccess { p ->
                    memWallets[address] = System.currentTimeMillis() to p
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

    fun verifySeeker(host: ComponentActivity) {
        if (_uiState.value.isWalletBusy) return
        host.lifecycleScope.launch {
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
                if (e.code != SeekerConnectException.Code.CANCELLED) {
                    _uiState.update { it.copy(walletError = "Verification cancelled (${e.code})") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(walletError = e.message ?: "Verification failed") }
            } finally {
                _uiState.update { it.copy(isWalletBusy = false) }
            }
        }
    }

    companion object {
        const val SOL_MINT = "So11111111111111111111111111111111111111112"
        const val USDC_MINT = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    }
}
