import type {
  AlertTokenSnapshot,
  ChartRange,
  ContractSafety,
  ExitLiquidityRadar,
  ExitVerdict,
  MarketTab,
  MarketToken,
  OhlcvCandle,
  PoolTrade,
  TokenDetailPayload,
  TokenInsight,
  TopHolder,
  TopTrader,
  WalletHolding,
} from "./types";

const CG_BASE = "https://pro-api.coingecko.com/api/v3";

const STABLE_MINTS = new Set([
  "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v", // USDC
  "Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB", // USDT
  "2b1kV6DkPAnxd5ixfnxCpjxmKwqjjaYmCZfHsFu24GXo", // PYUSD
  "USDSwr9ApdHk5bvJKMjzff41FfuX8bSxdKcR81vTwcA", // USDS
]);

const SOL_MINT = "So11111111111111111111111111111111111111112";
const NATIVE_SOL_CG_ADDR = "11111111111111111111111111111111";

const WELL_KNOWN_LOGOS: Record<string, string> = {
  [SOL_MINT]: "https://coin-images.coingecko.com/coins/images/4128/large/solana.png",
  [NATIVE_SOL_CG_ADDR]: "https://coin-images.coingecko.com/coins/images/4128/large/solana.png",
  EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v:
    "https://coin-images.coingecko.com/coins/images/6319/large/usdc.png",
  Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB:
    "https://coin-images.coingecko.com/coins/images/325/large/Tether.png",
};

const WELL_KNOWN_SYMBOLS: Record<string, string> = {
  SOL: SOL_MINT,
  WSOL: SOL_MINT,
  BONK: "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
  JUP: "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
  WIF: "EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm",
  PYTH: "HZ1JovNiVvGrGNiiYvEozEVgZ58xaU3RKwX8eACQBCt3",
  RAY: "4k3Dyjzvzp8eMZWUXbBCjEvwSkkk59S5iCNLY3QrkX6R",
  JTO: "jtojtomepa8beP8AuQc6eXt5FriJwfFMwQx2v2f9mCL",
  PENGU: "2zMMhcVQEXDtdEjfvsFS7o7D5oUodfJHE8vd1gnBouau",
  FARTCOIN: "9BB6NFEcjBCtnNLFko2FqVQBq8HHM13kCyYcdQbgpump",
  POPCAT: "7GCihgDB8fe6KNjn2MYtkzZcRjQy3t9GHdC8uHYmW2hr",
  TRUMP: "6p6xgHyF7AeE6TZkSmFsko444wqoP15icUSqi2jfGiPN",
};

interface CacheEntry<T> {
  data: T;
  expiresAt: number;
}

const cache = new Map<string, CacheEntry<unknown>>();

function getCached<T>(key: string): T | null {
  const hit = cache.get(key);
  if (!hit) return null;
  if (Date.now() > hit.expiresAt) {
    cache.delete(key);
    return null;
  }
  return hit.data as T;
}

function setCached<T>(key: string, data: T, ttlMs: number): T {
  cache.set(key, { data, expiresAt: Date.now() + ttlMs });
  return data;
}

export function clearCoingeckoCache() {
  cache.clear();
}

export function getApiKey(): string {
  const key = process.env.COINGECKO_API_KEY?.trim();
  if (!key) {
    throw new Error("Missing COINGECKO_API_KEY on server proxy.");
  }
  return key;
}

export async function cgFetch<T>(path: string, ttlMs = 30_000): Promise<T> {
  const cached = getCached<T>(path);
  if (cached !== null) return cached;

  const res = await fetch(`${CG_BASE}${path}`, {
    headers: {
      "x-cg-pro-api-key": getApiKey(),
      Accept: "application/json",
    },
    cache: "no-store",
  });

  if (!res.ok) {
    const body = await res.text().catch(() => "");
    throw new Error(`CoinGecko ${res.status} on ${path}: ${body.slice(0, 180)}`);
  }

  const json = (await res.json()) as T;
  if (ttlMs > 0) {
    setCached(path, json, ttlMs);
  }
  return json;
}

export function parseNum(value: unknown): number | null {
  if (typeof value === "number" && Number.isFinite(value)) return value;
  if (typeof value === "string" && value.trim() !== "") {
    const parsed = Number(value);
    if (Number.isFinite(parsed)) return parsed;
  }
  return null;
}

export function isSolanaBase58Address(raw: string): boolean {
  const trimmed = raw.trim();
  return /^[1-9A-HJ-NP-Za-km-z]{32,44}$/.test(trimmed);
}

/**
 * Reconstructs a real 7-point intraday trajectory directly from CoinGecko's live
 * price_change_percentage checkpoints (h24 -> h6 -> h1 -> m30 -> m15 -> m5 -> now).
 */
export function reconstructSparkline(
  priceUsd: number,
  changes: {
    h24?: number | null;
    h6?: number | null;
    h1?: number | null;
    m30?: number | null;
    m15?: number | null;
    m5?: number | null;
  }
): number[] {
  if (!Number.isFinite(priceUsd) || priceUsd <= 0) return [];
  const back = (pct: number | null | undefined): number | null => {
    if (pct === null || pct === undefined || !Number.isFinite(pct)) return null;
    const denom = 1 + pct / 100;
    if (denom <= 0.01) return null;
    return priceUsd / denom;
  };
  const points = [
    back(changes.h24),
    back(changes.h6),
    back(changes.h1),
    back(changes.m30),
    back(changes.m15),
    back(changes.m5),
    priceUsd,
  ].filter((v): v is number => v !== null && Number.isFinite(v) && v > 0);
  return points.length >= 2 ? points : [priceUsd, priceUsd];
}

interface RawIncludedItem {
  id: string;
  type: string;
  attributes?: Record<string, unknown>;
}

interface RawPoolItem {
  id: string;
  type: string;
  attributes?: Record<string, unknown>;
  relationships?: {
    base_token?: { data?: { id?: string } };
    quote_token?: { data?: { id?: string } };
    dex?: { data?: { id?: string } };
  };
}

function stripSolanaPrefix(id: string | undefined): string {
  if (!id) return "";
  return id.startsWith("solana_") ? id.slice("solana_".length) : id;
}

function cleanImageUrl(raw: unknown): string | null {
  if (typeof raw !== "string") return null;
  const trimmed = raw.trim();
  if (!trimmed || trimmed === "missing.png" || trimmed.includes("missing.png")) return null;
  if (trimmed.startsWith("ipfs://")) {
    const cid = trimmed.slice("ipfs://".length).replace(/^ipfs\//, "");
    return cid ? `https://cf-ipfs.com/ipfs/${cid}` : null;
  }
  if (trimmed.startsWith("http://")) {
    return `https://${trimmed.slice("http://".length)}`;
  }
  if (!trimmed.startsWith("https://")) return null;
  return trimmed;
}

export function parsePoolToMarketToken(
  pool: RawPoolItem,
  includedTokens: Map<string, Record<string, unknown>>
): MarketToken | null {
  const attr = pool.attributes ?? {};
  const baseId = pool.relationships?.base_token?.data?.id ?? "";
  const mint = stripSolanaPrefix(baseId);
  if (!mint) return null;

  const tokenAttr = includedTokens.get(baseId) ?? {};
  const poolName = String(attr.name ?? "");
  const fallbackSymbol = poolName.split("/")[0]?.trim() || mint.slice(0, 6);
  const symbol = String(tokenAttr.symbol ?? fallbackSymbol).trim().toUpperCase();
  const name = String(tokenAttr.name ?? symbol).trim();

  const priceUsd = parseNum(attr.base_token_price_usd) ?? 0;
  if (priceUsd <= 0) return null;

  const pc = (attr.price_change_percentage as Record<string, unknown> | undefined) ?? {};
  const priceChange5m = parseNum(pc.m5);
  const priceChange1h = parseNum(pc.h1);
  const priceChange6h = parseNum(pc.h6);
  const priceChange24h = parseNum(pc.h24);
  const priceChange15m = parseNum(pc.m15);
  const priceChange30m = parseNum(pc.m30);

  const vol = (attr.volume_usd as Record<string, unknown> | undefined) ?? {};
  const volume24hUsd = parseNum(vol.h24) ?? 0;
  const liquidityUsd = parseNum(attr.reserve_in_usd) ?? 0;
  const fdvUsd = parseNum(attr.fdv_usd);
  const marketCapUsd = parseNum(attr.market_cap_usd);

  const txs = (attr.transactions as Record<string, unknown> | undefined) ?? {};
  const h24Tx = (txs.h24 as Record<string, unknown> | undefined) ?? {};
  const buys24h = parseNum(h24Tx.buys) ?? 0;
  const sells24h = parseNum(h24Tx.sells) ?? 0;
  const totalTx = buys24h + sells24h;
  const buyRatio = totalTx > 0 ? Math.max(0, Math.min(1, buys24h / totalTx)) : 0.5;

  const dexRaw = pool.relationships?.dex?.data?.id ?? "solana";
  const dexName = dexRaw
    .replace(/-/g, " ")
    .replace(/\b\w/g, (c) => c.toUpperCase());

  const imageUrl =
    cleanImageUrl(tokenAttr.image_url) ?? WELL_KNOWN_LOGOS[mint] ?? null;

  const decimals = parseNum(tokenAttr.decimals) ?? 6;
  const coingeckoCoinId =
    typeof tokenAttr.coingecko_coin_id === "string" && tokenAttr.coingecko_coin_id
      ? tokenAttr.coingecko_coin_id
      : null;

  return {
    mint,
    poolAddress: String(attr.address ?? stripSolanaPrefix(pool.id)),
    symbol,
    name,
    imageUrl,
    dexName,
    priceUsd,
    priceChange5m,
    priceChange1h,
    priceChange24h,
    volume24hUsd,
    liquidityUsd,
    fdvUsd,
    marketCapUsd,
    buys24h,
    sells24h,
    buyRatio,
    sparkline: reconstructSparkline(priceUsd, {
      h24: priceChange24h,
      h6: priceChange6h,
      h1: priceChange1h,
      m30: priceChange30m,
      m15: priceChange15m,
      m5: priceChange5m,
    }),
    coingeckoCoinId,
    decimals,
  };
}

function buildTokenMap(included: RawIncludedItem[] | undefined): Map<string, Record<string, unknown>> {
  const map = new Map<string, Record<string, unknown>>();
  for (const item of included ?? []) {
    if (item.type === "token" && item.attributes) {
      map.set(item.id, item.attributes);
    }
  }
  return map;
}

function isCleanMarketSymbol(symbol: string): boolean {
  return /^[A-Za-z0-9._$\- ]{1,16}$/.test(symbol.trim());
}

function dedupeMarketTokens(tokens: MarketToken[], skipStables: boolean, filterSpoofs = false): MarketToken[] {
  const byMint = new Map<string, MarketToken>();
  for (const token of tokens) {
    if (skipStables && STABLE_MINTS.has(token.mint)) continue;
    if (filterSpoofs && (!isCleanMarketSymbol(token.symbol) || token.liquidityUsd < 10_000)) continue;
    const existing = byMint.get(token.mint);
    if (!existing || token.liquidityUsd > existing.liquidityUsd) {
      byMint.set(token.mint, token);
    }
  }
  return Array.from(byMint.values());
}

export async function fetchMarkets(tab: MarketTab): Promise<MarketToken[]> {
  let primaryPath: string;
  if (tab === "trending") {
    primaryPath = "/onchain/networks/solana/trending_pools?include=base_token&page=1";
  } else if (tab === "volume") {
    primaryPath =
      "/onchain/pools/megafilter?networks=solana&sort=h24_volume_usd_desc&min_reserve_in_usd=10000&include=base_token&page=1";
  } else {
    primaryPath =
      "/onchain/pools/megafilter?networks=solana&sort=h24_price_change_percentage_desc&min_reserve_in_usd=25000&min_h24_volume_usd=10000&include=base_token&page=1";
  }

  const paths =
    tab === "trending"
      ? [primaryPath]
      : [primaryPath, "/onchain/networks/solana/trending_pools?include=base_token&page=1"];

  const responses = await Promise.allSettled(
    paths.map((p) =>
      cgFetch<{ data?: RawPoolItem[]; included?: RawIncludedItem[] }>(p, 45_000)
    )
  );

  const combined: MarketToken[] = [];
  for (const r of responses) {
    if (r.status !== "fulfilled") continue;
    const tokenMap = buildTokenMap(r.value.included);
    for (const pool of r.value.data ?? []) {
      const parsed = parsePoolToMarketToken(pool, tokenMap);
      if (parsed) combined.push(parsed);
    }
  }

  if (combined.length === 0) {
    throw new Error("Unable to load Solana pools from CoinGecko Pro.");
  }

  let deduped = dedupeMarketTokens(combined, tab !== "volume", true);
  if (deduped.length < 6) {
    deduped = dedupeMarketTokens(combined, tab !== "volume", false);
  }

  if (tab === "gainers") {
    deduped = deduped.sort((a, b) => (b.priceChange24h ?? -999) - (a.priceChange24h ?? -999));
  } else if (tab === "volume") {
    deduped = deduped.sort((a, b) => b.volume24hUsd - a.volume24hUsd);
  }

  const top = deduped.slice(0, 20);
  // Enrich any tokens missing logos in a single fast multi-token batch call
  const missingLogos = top.filter((t) => !t.imageUrl).map((t) => t.mint).slice(0, 15);
  if (missingLogos.length > 0) {
    try {
      const snaps = await fetchAlertSnapshots(missingLogos);
      for (const token of top) {
        if (!token.imageUrl && snaps[token.mint]?.imageUrl) {
          token.imageUrl = snaps[token.mint].imageUrl;
        }
      }
    } catch {
      // Optional logo enrichment
    }
  }
  return top;
}

export async function searchSolanaTokens(rawQuery: string): Promise<MarketToken[]> {
  const cleaned = rawQuery.trim().replace(/^\$/, "");
  if (!cleaned) return [];

  const maybeKnownMint = WELL_KNOWN_SYMBOLS[cleaned.toUpperCase()];
  if (isSolanaBase58Address(cleaned) || maybeKnownMint) {
    const mint = maybeKnownMint ?? cleaned;
    try {
      const tokenRes = await cgFetch<{
        data?: { id: string; attributes?: Record<string, unknown> };
        included?: RawPoolItem[];
      }>(`/onchain/networks/solana/tokens/${mint}?include=top_pools`, 30_000);
      const tokenAttr = tokenRes.data?.attributes ?? {};
      const tokenMap = new Map<string, Record<string, unknown>>();
      tokenMap.set(`solana_${mint}`, tokenAttr);
      const pools = (tokenRes.included ?? []).filter((item) => item.type === "pool");
      const parsed = pools
        .map((pool) => parsePoolToMarketToken(pool, tokenMap))
        .filter((t): t is MarketToken => t !== null);
      if (parsed.length > 0) {
        return dedupeMarketTokens(parsed, false);
      }
    } catch {
      // Fall through to search/pools
    }
  }

  const res = await cgFetch<{ data?: RawPoolItem[]; included?: RawIncludedItem[] }>(
    `/onchain/search/pools?query=${encodeURIComponent(cleaned)}&network=solana&include=base_token`,
    30_000
  );
  const tokenMap = buildTokenMap(res.included);
  const parsed = (res.data ?? [])
    .map((p) => parsePoolToMarketToken(p, tokenMap))
    .filter((t): t is MarketToken => t !== null);

  return dedupeMarketTokens(parsed, false).slice(0, 12);
}

function getOhlcvParams(range: ChartRange): { timeframe: string; aggregate: number; limit: number } {
  switch (range) {
    case "1H":
      return { timeframe: "minute", aggregate: 1, limit: 60 };
    case "24H":
      return { timeframe: "minute", aggregate: 15, limit: 96 };
    case "7D":
      return { timeframe: "hour", aggregate: 4, limit: 42 };
    case "30D":
      return { timeframe: "day", aggregate: 1, limit: 30 };
  }
}

function parseAuthorityFlag(raw: unknown): boolean | null {
  if (typeof raw === "boolean") return raw;
  if (typeof raw === "string") {
    const lower = raw.trim().toLowerCase();
    if (lower === "yes" || lower === "true" || lower === "enabled" || lower === "active") return true;
    if (lower === "no" || lower === "false" || lower === "disabled" || lower === "revoked") return false;
  }
  return null;
}

export function extractContractSafety(
  infoAttr: Record<string, unknown> | null | undefined,
  poolAttr: Record<string, unknown> | null | undefined,
  nowMs: number = Date.now()
): ContractSafety {
  const info = infoAttr ?? {};
  const pool = poolAttr ?? {};
  const mintAuthorityActive = parseAuthorityFlag(info.mint_authority);
  const freezeAuthorityActive = parseAuthorityFlag(info.freeze_authority);
  const lockedLiquidityPct = parseNum(pool.locked_liquidity_percentage);
  const poolCreatedAt =
    typeof pool.pool_created_at === "string" && pool.pool_created_at.trim()
      ? pool.pool_created_at.trim()
      : null;

  let poolAgeHours: number | null = null;
  if (poolCreatedAt) {
    const createdMs = Date.parse(poolCreatedAt);
    if (Number.isFinite(createdMs) && nowMs >= createdMs) {
      poolAgeHours = Number(((nowMs - createdMs) / 3_600_000).toFixed(1));
    }
  }

  const devHoldingPct = parseNum(info.developer_holding_percentage);
  const lp = (info.launchpad_details as Record<string, unknown> | null | undefined) ?? null;
  const launchpadGraduationPct = lp ? parseNum(lp.graduation_percentage) : null;
  const launchpadCompleted =
    lp && typeof lp.completed === "boolean" ? lp.completed : null;

  return {
    mintAuthorityActive,
    freezeAuthorityActive,
    lockedLiquidityPct,
    poolCreatedAt,
    poolAgeHours,
    devHoldingPct,
    launchpadGraduationPct,
    launchpadCompleted,
  };
}

export function computeExitLiquidityRadar(
  livePriceUsd: number,
  rawTraders: Array<Record<string, unknown>>,
  safety: ContractSafety
): ExitLiquidityRadar {
  const slice = rawTraders.slice(0, 10);
  let winnersHoldingCount = 0;
  let winnersExitedCount = 0;
  let weightedEntrySum = 0;
  let weightUsdSum = 0;

  for (const t of slice) {
    const boughtQty = parseNum(t.total_buy_token_amount) ?? 0;
    const soldQty = parseNum(t.total_sell_token_amount) ?? 0;
    const tokenBalance = parseNum(t.token_balance);

    let stillHolding = false;
    if (boughtQty > 0) {
      const remainingRatio = Math.max(0, boughtQty - soldQty) / boughtQty;
      stillHolding = remainingRatio >= 0.15;
    } else if (tokenBalance !== null && tokenBalance > 0) {
      stillHolding = true;
    }

    if (stillHolding) winnersHoldingCount++;
    else winnersExitedCount++;

    const avgBuy = parseNum(t.average_buy_price_usd);
    const buyUsd = parseNum(t.total_buy_usd) ?? 0;
    if (avgBuy !== null && avgBuy > 0) {
      const w = buyUsd > 0 ? buyUsd : 1;
      weightedEntrySum += avgBuy * w;
      weightUsdSum += w;
    }
  }

  const tradersAnalyzed = slice.length;
  const winnersAvgEntryUsd = weightUsdSum > 0 ? weightedEntrySum / weightUsdSum : null;
  const priceVsWinnersMultiple =
    winnersAvgEntryUsd && winnersAvgEntryUsd > 0 && livePriceUsd > 0
      ? Number((livePriceUsd / winnersAvgEntryUsd).toFixed(2))
      : null;

  let verdict: ExitVerdict = "MIXED";
  let headline = "Neutral entry — monitor live pool flow";

  if (safety.mintAuthorityActive === true) {
    verdict = "DANGER";
    headline = "Danger — active mint authority can dilute supply";
  } else if (safety.freezeAuthorityActive === true) {
    verdict = "DANGER";
    headline = "Danger — freeze authority can lock your wallet";
  } else if (tradersAnalyzed >= 3) {
    const exitedShare = winnersExitedCount / tradersAnalyzed;
    if (
      exitedShare >= 0.7 ||
      (priceVsWinnersMultiple !== null && priceVsWinnersMultiple >= 2.5 && exitedShare >= 0.5)
    ) {
      verdict = "CROWDED";
      let multStr = "";
      if (priceVsWinnersMultiple !== null) {
        if (priceVsWinnersMultiple >= 1.05) {
          multStr = ` (${priceVsWinnersMultiple.toFixed(1)}x above winners' avg)`;
        } else if (priceVsWinnersMultiple < 0.95) {
          multStr = ` (${Math.round((1 - priceVsWinnersMultiple) * 100)}% below winners' avg)`;
        } else {
          multStr = " (near winners' avg)";
        }
      }
      headline = `Exit risk — ${winnersExitedCount}/${tradersAnalyzed} top winners out${multStr}`;
    } else if (
      winnersHoldingCount / tradersAnalyzed >= 0.6 &&
      (priceVsWinnersMultiple === null || priceVsWinnersMultiple <= 1.8)
    ) {
      verdict = "EARLY";
      headline = `Early entry — ${winnersHoldingCount}/${tradersAnalyzed} top winners still holding`;
    } else {
      verdict = "MIXED";
      headline = `Mixed flow — ${winnersHoldingCount}/${tradersAnalyzed} top winners holding`;
    }
  }

  return {
    verdict,
    headline,
    tradersAnalyzed,
    winnersHoldingCount,
    winnersExitedCount,
    winnersAvgEntryUsd,
    priceVsWinnersMultiple,
  };
}

export function mergeWalletTokenStats(
  holdings: WalletHolding[],
  rawTokenStats: Array<Record<string, unknown>> | undefined
): WalletHolding[] {
  if (!rawTokenStats || rawTokenStats.length === 0) return holdings;
  const byMint = new Map<string, Record<string, unknown>>();
  for (const row of rawTokenStats) {
    const rawAddr = String(row.address ?? "").trim();
    if (!rawAddr) continue;
    const mint = rawAddr === NATIVE_SOL_CG_ADDR ? SOL_MINT : rawAddr;
    byMint.set(mint, row);
  }
  return holdings.map((h) => {
    const stat = byMint.get(h.mint);
    if (!stat) return h;
    return {
      ...h,
      averageBuyPriceUsd: parseNum(stat.average_buy_price_usd),
      realizedPnlUsd: parseNum(stat.realized_pnl_usd),
      unrealizedPnlUsd: parseNum(stat.unrealized_pnl_usd),
    };
  });
}

export async function fetchTokenDetail(
  rawQuery: string,
  range: ChartRange = "24H",
  hintPoolAddress?: string
): Promise<TokenDetailPayload> {
  const cleaned = rawQuery.trim().replace(/^\$/, "");
  const isDirectMint = isSolanaBase58Address(cleaned);
  const { timeframe, aggregate, limit } = getOhlcvParams(range);

  // Fast-path: when mint + poolAddress are known, fire ALL CoinGecko Pro endpoints in ONE parallel wave
  const fastMint = isDirectMint ? cleaned : WELL_KNOWN_SYMBOLS[cleaned.toUpperCase()];
  const fastPool = hintPoolAddress && isSolanaBase58Address(hintPoolAddress) ? hintPoolAddress : null;

  let token: MarketToken | undefined;
  let ohlcvPromise: Promise<{ data?: { attributes?: { ohlcv_list?: number[][] } } }> | null = null;
  let holdersPromise: Promise<{ data?: { attributes?: { holders?: Array<Record<string, unknown>> } } }> | null = null;
  let holdersChartPromise: Promise<{ data?: { attributes?: { token_holders_list?: Array<[string, number]> } } }> | null = null;
  let topTradersPromise: Promise<{ data?: { attributes?: { traders?: Array<Record<string, unknown>> } } }> | null = null;
  let tradesPromise: Promise<{ data?: Array<{ attributes?: Record<string, unknown> }> }> | null = null;
  let infoPromise: Promise<{ data?: { attributes?: Record<string, unknown> } }> | null = null;
  let poolInfoPromise: Promise<{ data?: { attributes?: Record<string, unknown> } }> | null = null;
  const solInsightsPromise = cgFetch<Array<Record<string, unknown>>>(
    `/insights?coin_id=solana&per_page=2`,
    180_000
  );

  if (fastMint && fastPool) {
    ohlcvPromise = cgFetch(
      `/onchain/networks/solana/pools/${fastPool}/ohlcv/${timeframe}?aggregate=${aggregate}&limit=${limit}`,
      30_000
    );
    holdersPromise = cgFetch(
      `/onchain/networks/solana/tokens/${fastMint}/top_holders?holders=10`,
      120_000
    );
    holdersChartPromise = cgFetch(
      `/onchain/networks/solana/tokens/${fastMint}/holders_chart?days=7`,
      120_000
    );
    topTradersPromise = cgFetch(
      `/onchain/networks/solana/tokens/${fastMint}/top_traders?traders=10`,
      120_000
    );
    tradesPromise = cgFetch(
      `/onchain/networks/solana/pools/${fastPool}/trades?trade_volume_in_usd_greater_than=250`,
      20_000
    );
    infoPromise = cgFetch(`/onchain/networks/solana/tokens/${fastMint}/info`, 300_000);
    poolInfoPromise = cgFetch(`/onchain/networks/solana/pools/${fastPool}`, 120_000);
  }

  const candidates = await searchSolanaTokens(rawQuery);
  token = candidates[0];
  if (!token) {
    throw new Error(`Token not found on Solana: ${rawQuery}`);
  }

  const [ohlcvRes, holdersRes, holdersChartRes, topTradersRes, tradesRes, infoRes, poolInfoRes, solInsightsRes] =
    await Promise.allSettled([
      ohlcvPromise ??
        cgFetch<{ data?: { attributes?: { ohlcv_list?: number[][] } } }>(
          `/onchain/networks/solana/pools/${token.poolAddress}/ohlcv/${timeframe}?aggregate=${aggregate}&limit=${limit}`,
          30_000
        ),
      holdersPromise ??
        cgFetch<{
          data?: { attributes?: { holders?: Array<Record<string, unknown>> } };
        }>(`/onchain/networks/solana/tokens/${token.mint}/top_holders?holders=10`, 120_000),
      holdersChartPromise ??
        cgFetch<{
          data?: { attributes?: { token_holders_list?: Array<[string, number]> } };
        }>(`/onchain/networks/solana/tokens/${token.mint}/holders_chart?days=7`, 120_000),
      topTradersPromise ??
        cgFetch<{
          data?: { attributes?: { traders?: Array<Record<string, unknown>> } };
        }>(`/onchain/networks/solana/tokens/${token.mint}/top_traders?traders=10`, 120_000),
      tradesPromise ??
        cgFetch<{
          data?: Array<{ attributes?: Record<string, unknown> }>;
        }>(
          `/onchain/networks/solana/pools/${token.poolAddress}/trades?trade_volume_in_usd_greater_than=250`,
          20_000
        ),
      infoPromise ??
        cgFetch<{
          data?: { attributes?: Record<string, unknown> };
        }>(`/onchain/networks/solana/tokens/${token.mint}/info`, 300_000),
      poolInfoPromise ??
        cgFetch<{
          data?: { attributes?: Record<string, unknown> };
        }>(`/onchain/networks/solana/pools/${token.poolAddress}`, 120_000),
      solInsightsPromise,
    ]);

  // Enrich token metadata from /info & /pools/{pool}
  let gtScore: number | null = null;
  const infoAttr = infoRes.status === "fulfilled" ? infoRes.value.data?.attributes : undefined;
  const poolAttr = poolInfoRes.status === "fulfilled" ? poolInfoRes.value.data?.attributes : undefined;
  if (infoAttr) {
    if (!token.imageUrl) {
      token.imageUrl = cleanImageUrl(infoAttr.image_url);
    }
    if (!token.coingeckoCoinId && typeof infoAttr.coingecko_coin_id === "string") {
      token.coingeckoCoinId = infoAttr.coingecko_coin_id;
    }
    const infoDecimals = parseNum(infoAttr.decimals);
    if (infoDecimals !== null) token.decimals = infoDecimals;
    gtScore = parseNum(infoAttr.gt_score);
  }
  const safety = extractContractSafety(infoAttr, poolAttr);

  // Parse OHLCV candles ascending by timestamp
  const candles: OhlcvCandle[] = [];
  if (ohlcvRes.status === "fulfilled") {
    const rawList = ohlcvRes.value.data?.attributes?.ohlcv_list ?? [];
    for (const row of rawList) {
      if (Array.isArray(row) && row.length >= 6) {
        candles.push({
          ts: Number(row[0]),
          open: Number(row[1]),
          high: Number(row[2]),
          low: Number(row[3]),
          close: Number(row[4]),
          volume: Number(row[5]),
        });
      }
    }
    candles.sort((a, b) => a.ts - b.ts);
  }

  // Top 10 holders
  const topHolders: TopHolder[] = [];
  let top10HolderPct: number | null = null;
  if (holdersRes.status === "fulfilled") {
    const list = holdersRes.value.data?.attributes?.holders ?? [];
    let sum = 0;
    for (const h of list.slice(0, 10)) {
      const pct = parseNum(h.percentage) ?? 0;
      sum += pct;
      topHolders.push({
        rank: parseNum(h.rank) ?? topHolders.length + 1,
        address: String(h.address ?? ""),
        label: typeof h.label === "string" && h.label.trim() ? h.label.trim() : null,
        percentage: pct,
        valueUsd: parseNum(h.value),
      });
    }
    if (topHolders.length > 0) {
      top10HolderPct = Number(sum.toFixed(2));
    }
  }

  // 7D holder count & trend
  let holderCount: number | null = null;
  let holderDelta7dPct: number | null = null;
  if (holdersChartRes.status === "fulfilled") {
    const series = holdersChartRes.value.data?.attributes?.token_holders_list ?? [];
    if (series.length >= 2) {
      const first = Number(series[0][1]);
      const last = Number(series[series.length - 1][1]);
      if (Number.isFinite(last) && last > 0) {
        holderCount = Math.round(last);
        if (Number.isFinite(first) && first > 0) {
          holderDelta7dPct = Number((((last - first) / first) * 100).toFixed(2));
        }
      }
    } else if (series.length === 1) {
      const only = Number(series[0][1]);
      if (Number.isFinite(only) && only > 0) holderCount = Math.round(only);
    }
  }

  // Smart-money top traders + Exit-Liquidity Radar
  const rawTradersList =
    topTradersRes.status === "fulfilled"
      ? topTradersRes.value.data?.attributes?.traders ?? []
      : [];
  const exitRadar = computeExitLiquidityRadar(token.priceUsd, rawTradersList, safety);

  const topTraders: TopTrader[] = [];
  for (const t of rawTradersList.slice(0, 5)) {
    const realized = parseNum(t.realized_pnl_usd);
    if (realized === null) continue;
    const boughtQty = parseNum(t.total_buy_token_amount) ?? 0;
    const soldQty = parseNum(t.total_sell_token_amount) ?? 0;
    const stillHolding = boughtQty > 0 ? Math.max(0, boughtQty - soldQty) / boughtQty >= 0.15 : false;
    topTraders.push({
      address: String(t.address ?? ""),
      realizedPnlUsd: realized,
      unrealizedPnlUsd: parseNum(t.unrealized_pnl_usd),
      totalBuyUsd: parseNum(t.total_buy_usd) ?? 0,
      totalSellUsd: parseNum(t.total_sell_usd) ?? 0,
      buyCount: parseNum(t.total_buy_count) ?? 0,
      sellCount: parseNum(t.total_sell_count) ?? 0,
      averageBuyPriceUsd: parseNum(t.average_buy_price_usd),
      stillHolding,
    });
  }

  // Recent whale pool trades (great fallback/complement to topTraders)
  const recentWhaleTrades: PoolTrade[] = [];
  if (tradesRes.status === "fulfilled") {
    for (const item of (tradesRes.value.data ?? []).slice(0, 8)) {
      const a = item.attributes ?? {};
      const volUsd = parseNum(a.volume_in_usd) ?? 0;
      if (volUsd <= 0) continue;
      recentWhaleTrades.push({
        txHash: String(a.tx_hash ?? ""),
        timestamp: String(a.block_timestamp ?? ""),
        kind: a.kind === "sell" ? "sell" : "buy",
        volumeUsd: volUsd,
        traderAddress: String(a.tx_from_address ?? ""),
      });
    }
  }

  // CoinGecko Pro /insights (reuse already-fetched Solana insights to avoid extra sequential hop)
  const insights: TokenInsight[] = [];
  if (token.coingeckoCoinId && token.coingeckoCoinId !== "solana") {
    try {
      const raw = await cgFetch<Array<Record<string, unknown>>>(
        `/insights?coin_id=${encodeURIComponent(token.coingeckoCoinId)}&per_page=2`,
        180_000
      );
      if (Array.isArray(raw)) {
        for (const row of raw.slice(0, 2)) {
          const title = String(row.title ?? "").trim();
          const description = String(row.description ?? "").trim();
          if (title) {
            insights.push({
              title,
              description,
              postedAt: String(row.posted_at ?? ""),
              isTokenSpecific: true,
            });
          }
        }
      }
    } catch {
      // Optional token-specific insight
    }
  }
  if (insights.length === 0 && solInsightsRes.status === "fulfilled" && Array.isArray(solInsightsRes.value)) {
    for (const row of solInsightsRes.value.slice(0, 2)) {
      const title = String(row.title ?? "").trim();
      const description = String(row.description ?? "").trim();
      if (title) {
        insights.push({
          title,
          description,
          postedAt: String(row.posted_at ?? ""),
          isTokenSpecific: false,
        });
      }
    }
  }

  return {
    token,
    range,
    candles,
    top10HolderPct,
    topHolders,
    holderCount,
    holderDelta7dPct,
    topTraders,
    recentWhaleTrades,
    insights,
    gtScore,
    exitRadar,
    safety,
    updatedAt: new Date().toISOString(),
  };
}

export async function fetchWalletBalancesAndPnl(walletAddress: string): Promise<{
  totalBalanceUsd: number;
  realizedPnlUsd: number | null;
  unrealizedPnlUsd: number | null;
  totalPnlUsd: number | null;
  holdings: WalletHolding[];
}> {
  const [balRes, pnlRes] = await Promise.allSettled([
    cgFetch<{
      data?: {
        attributes?: {
          total_value_usd?: string | number;
          balances?: Array<Record<string, unknown>>;
        };
      };
    }>(`/onchain/wallets/${walletAddress}/balances?networks=solana`, 30_000),
    cgFetch<{
      data?: {
        attributes?: {
          total_realized_pnl_usd?: string | number;
          total_unrealized_pnl_usd?: string | number;
          total_tokens?: number;
          token_stats?: Array<Record<string, unknown>>;
        };
      };
    }>(`/onchain/wallets/${walletAddress}/pnl?networks=solana`, 45_000),
  ]);

  let totalBalanceUsd = 0;
  const holdingsByMint = new Map<string, WalletHolding>();

  if (balRes.status === "fulfilled") {
    const attr = balRes.value.data?.attributes ?? {};
    totalBalanceUsd = parseNum(attr.total_value_usd) ?? 0;
    const rawBalances = attr.balances ?? [];
    for (const row of rawBalances) {
      const rawAddr = String(row.address ?? "");
      const mint = rawAddr === NATIVE_SOL_CG_ADDR ? SOL_MINT : rawAddr;
      const balance = parseNum(row.balance) ?? 0;
      const priceUsd = parseNum(row.price_usd) ?? 0;
      const valueUsd = parseNum(row.value_usd) ?? balance * priceUsd;
      if (!mint || balance <= 0) continue;

      const existing = holdingsByMint.get(mint);
      if (existing) {
        existing.balance += balance;
        existing.valueUsd += valueUsd;
        if (!existing.imageUrl) {
          existing.imageUrl = cleanImageUrl(row.image_url) ?? WELL_KNOWN_LOGOS[mint] ?? null;
        }
      } else {
        holdingsByMint.set(mint, {
          mint,
          symbol: String(row.symbol ?? "").toUpperCase() || mint.slice(0, 4),
          name: String(row.name ?? row.symbol ?? "Token"),
          imageUrl: cleanImageUrl(row.image_url) ?? WELL_KNOWN_LOGOS[mint] ?? null,
          balance,
          priceUsd,
          valueUsd,
          priceChange24h: parseNum(row.h24_price_change_percentage),
          decimals: parseNum(row.decimals) ?? 6,
        });
      }
    }
  }
  const holdings: WalletHolding[] = Array.from(holdingsByMint.values()).sort(
    (a, b) => b.valueUsd - a.valueUsd
  );

  // Enrich missing token logos in 1 batch multi-token call
  const missingLogoMints = holdings
    .filter((h) => !h.imageUrl && isSolanaBase58Address(h.mint) && h.mint !== SOL_MINT)
    .slice(0, 15)
    .map((h) => h.mint);
  if (missingLogoMints.length > 0) {
    try {
      const snaps = await fetchAlertSnapshots(missingLogoMints);
      for (const h of holdings) {
        if (!h.imageUrl && snaps[h.mint]?.imageUrl) {
          h.imageUrl = snaps[h.mint].imageUrl;
        }
      }
    } catch {
      // Optional logo enrichment
    }
  }

  let realizedPnlUsd: number | null = null;
  let unrealizedPnlUsd: number | null = null;
  let totalPnlUsd: number | null = null;
  let rawTokenStats: Array<Record<string, unknown>> | undefined;

  if (pnlRes.status === "fulfilled") {
    const attr = pnlRes.value.data?.attributes ?? {};
    const totalTokens = parseNum(attr.total_tokens) ?? 0;
    const r = parseNum(attr.total_realized_pnl_usd);
    const u = parseNum(attr.total_unrealized_pnl_usd);
    rawTokenStats = Array.isArray(attr.token_stats) ? attr.token_stats : undefined;
    if (totalTokens > 0 || (r !== null && r !== 0) || (u !== null && u !== 0)) {
      realizedPnlUsd = r ?? 0;
      unrealizedPnlUsd = u ?? 0;
      totalPnlUsd = (realizedPnlUsd ?? 0) + (unrealizedPnlUsd ?? 0);
    }
  }

  const enrichedHoldings = mergeWalletTokenStats(holdings, rawTokenStats);

  return {
    totalBalanceUsd,
    realizedPnlUsd,
    unrealizedPnlUsd,
    totalPnlUsd,
    holdings: enrichedHoldings.slice(0, 25),
  };
}

export async function fetchAlertSnapshots(
  mints: string[]
): Promise<Record<string, AlertTokenSnapshot>> {
  const unique = Array.from(
    new Set(mints.map((m) => m.trim()).filter((m) => isSolanaBase58Address(m)))
  ).slice(0, 25);

  if (unique.length === 0) return {};

  const res = await cgFetch<{
    data?: Array<{ attributes?: Record<string, unknown> }>;
  }>(`/onchain/networks/solana/tokens/multi/${unique.join(",")}`, 20_000);

  const out: Record<string, AlertTokenSnapshot> = {};
  for (const item of res.data ?? []) {
    const attr = item.attributes ?? {};
    const mint = String(attr.address ?? "");
    const priceUsd = parseNum(attr.price_usd);
    if (!mint || priceUsd === null || priceUsd <= 0) continue;
    out[mint] = {
      mint,
      symbol: String(attr.symbol ?? "").toUpperCase(),
      name: String(attr.name ?? ""),
      imageUrl: cleanImageUrl(attr.image_url) ?? WELL_KNOWN_LOGOS[mint] ?? null,
      priceUsd,
      priceChange24h: null,
      liquidityUsd: parseNum(attr.total_reserve_in_usd) ?? 0,
    };
  }
  return out;
}

export async function pingCoinGecko(): Promise<boolean> {
  try {
    await cgFetch<{ gecko_says?: string }>("/ping", 60_000);
    return true;
  } catch {
    return false;
  }
}
