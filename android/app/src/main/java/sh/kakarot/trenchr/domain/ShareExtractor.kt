package sh.kakarot.trenchr.domain

/**
 * Silently extracts a Solana contract address or ticker symbol from any shared
 * screenshot text, chart caption, tweet, or DEX link so Trenchr drops directly
 * onto that coin's live chart and swap view.
 */
object ShareExtractor {
    private val solanaUriMintRegex = Regex(
        """(?:spl-token=|solana:)([1-9A-HJ-NP-Za-km-z]{32,44})""",
        RegexOption.IGNORE_CASE,
    )
    private val skrDomainRegex = Regex(
        """\b([a-z0-9][a-z0-9-]{0,31}\.skr)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val urlMintRegex = Regex(
        """(?:dexscreener\.com/solana/|pump\.fun/(?:coin/)?|birdeye\.so/token/|solscan\.io/token/|jup\.ag/swap/[^/\s]+-)([1-9A-HJ-NP-Za-km-z]{32,44})""",
        RegexOption.IGNORE_CASE,
    )
    private val base58Regex = Regex("""\b([1-9A-HJ-NP-Za-km-z]{32,44})\b""")
    private val cashtagRegex = Regex("""\$([A-Za-z][A-Za-z0-9]{1,12})\b""")
    private val pairRegex = Regex("""\b([A-Za-z][A-Za-z0-9]{1,10})\s*/\s*(?:SOL|USDC|USDT|USD)\b""")

    private val ignoredWords = setOf(
        "USD", "USDC", "USDT", "SOL", "WSOL", "BTC", "ETH", "DEX", "TVL", "FDV", "MCAP",
        "PNL", "ROI", "ATH", "ATL", "API", "BUY", "SELL", "LONG", "SHORT", "HTTP", "HTTPS",
    )

    fun extractTokenQuery(rawText: String): String? {
        val text = rawText.trim()
        if (text.isBlank()) return null

        // 1. Solana Pay / Blink QR URI or DEX / Pump / Birdeye / Solscan URL containing a Solana mint
        solanaUriMintRegex.find(text)?.groupValues?.getOrNull(1)?.let { candidate ->
            if (candidate.any { it.isDigit() } && candidate.any { it.isLetter() }) return candidate
        }
        urlMintRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }

        // 2. Explicit Solana base58 mint address anywhere in screenshot or text
        base58Regex.findAll(text)
            .map { it.groupValues[1] }
            .firstOrNull { candidate ->
                candidate.length in 32..44 &&
                    candidate.any { it.isDigit() } &&
                    candidate.any { it.isLetter() }
            }
            ?.let { return it }

        // 3. $CASHTAG mention (e.g. $BONK, $JUP, $PIPPIN)
        cashtagRegex.findAll(text)
            .map { it.groupValues[1].uppercase() }
            .firstOrNull { it !in ignoredWords }
            ?.let { return it }

        // 4. Trading pair header on a chart screenshot (e.g. "WIF / SOL", "BONK/USDC")
        pairRegex.findAll(text)
            .map { it.groupValues[1].uppercase() }
            .firstOrNull { it !in ignoredWords }
            ?.let { return it }

        // 5. Fallback if user shared a short single ticker word directly
        val cleaned = text.replace("$", "").trim()
        if (cleaned.matches(Regex("^[A-Za-z][A-Za-z0-9]{1,12}$"))) {
            return cleaned.uppercase()
        }

        return null
    }

    /**
     * Strict clipboard detector: ONLY fires when the user copied a real Solana contract address
     * or Solana DEX URL (DexScreener, Pump.fun, Birdeye, Solscan, Jupiter), never on normal prose.
     */
    fun extractClipboardMint(rawText: String?): ClipboardCandidate? {
        val text = rawText?.trim().orEmpty()
        if (text.length < 32 || text.length > 260) return null

        val urlMint = urlMintRegex.find(text)?.groupValues?.getOrNull(1)
        if (urlMint != null) {
            return ClipboardCandidate(mint = urlMint, displayLabel = Formatters.shortAddress(urlMint))
        }

        if (text.matches(Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")) &&
            text.any { it.isDigit() } &&
            text.any { it.isLetter() }
        ) {
            return ClipboardCandidate(mint = text, displayLabel = Formatters.shortAddress(text))
        }
        return null
    }

    /** Extracts a Seeker `.skr` domain name (e.g. `kakarot.skr`) from scanned text or user input. */
    fun extractSkrDomain(rawText: String?): String? {
        val text = rawText?.trim().orEmpty()
        if (text.isBlank()) return null
        return skrDomainRegex.find(text)?.groupValues?.getOrNull(1)?.lowercase()
    }
}
