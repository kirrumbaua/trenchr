import { describe, expect, it } from "vitest";
import {
  computeExitLiquidityRadar,
  extractContractSafety,
  isSolanaBase58Address,
  mergeWalletTokenStats,
  parsePoolToMarketToken,
  reconstructSparkline,
} from "@/lib/coingecko";
import { consumeChallengeToken, issueSiwsChallenge } from "@/lib/siws";
import { GET as getAssetLinks } from "@/app/api/assetlinks/route";

describe("coingecko parsers & sparkline", () => {
  it("validates Solana base58 mint and wallet addresses", () => {
    expect(isSolanaBase58Address("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263")).toBe(true);
    expect(isSolanaBase58Address("So11111111111111111111111111111111111111112")).toBe(true);
    expect(isSolanaBase58Address("BONK")).toBe(false);
    expect(isSolanaBase58Address("0x1234567890abcdef1234567890abcdef12345678")).toBe(false);
  });

  it("reconstructs exact chronological sparkline checkpoints from live percentage deltas", () => {
    const line = reconstructSparkline(100, {
      h24: 100, // 24h ago was 50
      h6: 25, // 6h ago was 80
      h1: 0, // 1h ago was 100
      m5: -20, // 5m ago was 125
    });
    expect(line).toHaveLength(5);
    expect(line[0]).toBeCloseTo(50, 4);
    expect(line[1]).toBeCloseTo(80, 4);
    expect(line[2]).toBeCloseTo(100, 4);
    expect(line[3]).toBeCloseTo(125, 4);
    expect(line[4]).toBeCloseTo(100, 4);
  });

  it("parses a CoinGecko Solana pool + included token object cleanly", () => {
    const included = new Map<string, Record<string, unknown>>([
      [
        "solana_DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
        {
          symbol: "Bonk",
          name: "Bonk",
          decimals: 5,
          image_url: "https://coin-images.coingecko.com/coins/images/28600/large/bonk.jpg",
          coingecko_coin_id: "bonk",
        },
      ],
    ]);

    const token = parsePoolToMarketToken(
      {
        id: "solana_5zpyutJu9ee6jFymDGoK7F6S5Kczqtc9FomP3ueKuyA9",
        type: "pool",
        attributes: {
          address: "5zpyutJu9ee6jFymDGoK7F6S5Kczqtc9FomP3ueKuyA9",
          name: "Bonk / SOL",
          base_token_price_usd: "0.0000018434",
          reserve_in_usd: "536800.5",
          fdv_usd: "162200000",
          market_cap_usd: "162200000",
          price_change_percentage: { m5: "1.2", h1: "4.5", h6: "-2.0", h24: "14.5" },
          volume_usd: { h24: "4200000" },
          transactions: { h24: { buys: 620, sells: 380 } },
        },
        relationships: {
          base_token: { data: { id: "solana_DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263" } },
          dex: { data: { id: "raydium-clmm" } },
        },
      },
      included
    );

    expect(token).not.toBeNull();
    expect(token!.symbol).toBe("BONK");
    expect(token!.priceUsd).toBeCloseTo(0.0000018434, 10);
    expect(token!.buyRatio).toBeCloseTo(0.62, 4);
    expect(token!.dexName).toBe("Raydium Clmm");
    expect(token!.imageUrl).toContain("bonk.jpg");
    expect(token!.sparkline.length).toBeGreaterThanOrEqual(4);
  });
});

describe("SIWS nonce challenge & replay protection", () => {
  it("issues valid Trenchr SIWS challenge and rejects replay consumption", () => {
    const challenge = issueSiwsChallenge("https://trenchr-proxy.vercel.app");
    expect(challenge.payload.domain).toBe("trenchr-proxy.vercel.app");
    expect(challenge.payload.statement).toContain("Trenchr");

    const consumed = consumeChallengeToken(challenge.token, challenge.payload.nonce);
    expect(consumed.nonce).toBe(challenge.payload.nonce);

    expect(() => consumeChallengeToken(challenge.token, challenge.payload.nonce)).toThrow(
      /already consumed/i
    );
  });

  it("rejects tampered tokens", () => {
    const challenge = issueSiwsChallenge("https://trenchr-proxy.vercel.app");
    expect(() =>
      consumeChallengeToken(`${challenge.token}tamper`, challenge.payload.nonce)
    ).toThrow(/signature/i);
  });
});

describe("Digital Asset Links strict MIME type", () => {
  it("serves exact application/json without charset suffix for Solana Mobile URISourceVerifier", async () => {
    const res = getAssetLinks();
    expect(res.status).toBe(200);
    expect(res.headers.get("content-type")).toBe("application/json");
    const body = await res.json();
    expect(body[0].target.package_name).toBe("sh.kakarot.trenchr");
    expect(body[0].target.sha256_cert_fingerprints[0]).toMatch(/^80:DC:8A:56:/);
  });
});

describe("Exit-Liquidity Radar, Contract Safety, and Wallet Entry Basis", () => {
  it("flags CROWDED exit-liquidity risk when most top winners already sold below current price", () => {
    const rawTraders = Array.from({ length: 10 }, (_, idx) => ({
      address: `Trader${idx}111111111111111111111111111111111`,
      realized_pnl_usd: "50000",
      average_buy_price_usd: "0.0047",
      total_buy_usd: "100000",
      total_buy_token_amount: "20000000",
      total_sell_token_amount: idx === 0 ? "5000000" : "21000000", // only 1 of 10 still holds
    }));
    const cleanSafety = extractContractSafety(
      { mint_authority: "no", freeze_authority: "no", developer_holding_percentage: "0.0" },
      { locked_liquidity_percentage: "100.0", pool_created_at: "2026-10-07T01:44:30Z" },
      Date.parse("2026-12-08T16:00:00Z")
    );

    const radar = computeExitLiquidityRadar(0.0128, rawTraders, cleanSafety);
    expect(radar.tradersAnalyzed).toBe(10);
    expect(radar.winnersHoldingCount).toBe(1);
    expect(radar.winnersExitedCount).toBe(9);
    expect(radar.winnersAvgEntryUsd).toBeCloseTo(0.0047, 5);
    expect(radar.priceVsWinnersMultiple).toBeCloseTo(2.72, 1);
    expect(radar.verdict).toBe("CROWDED");
    expect(radar.headline.toLowerCase()).toContain("9/10");
    expect(radar.headline.toLowerCase()).toContain("2.7x above");

    // Below winners' avg entry must NEVER say "above"
    const retracedRadar = computeExitLiquidityRadar(0.001, rawTraders, cleanSafety);
    expect(retracedRadar.verdict).toBe("CROWDED");
    expect(retracedRadar.headline.toLowerCase()).toContain("below");
    expect(retracedRadar.headline.toLowerCase()).not.toContain("above");
  });

  it("classifies EARLY entry when majority of top winners still hold near current price", () => {
    const rawTraders = Array.from({ length: 10 }, (_, idx) => ({
      address: `Early${idx}1111111111111111111111111111111111`,
      realized_pnl_usd: "12000",
      average_buy_price_usd: "0.0090",
      total_buy_usd: "40000",
      total_buy_token_amount: "4400000",
      total_sell_token_amount: idx < 7 ? "500000" : "4400000", // 7 of 10 still holding
    }));
    const cleanSafety = extractContractSafety(
      { mint_authority: "no", freeze_authority: "no", developer_holding_percentage: "1.2" },
      { locked_liquidity_percentage: "99.5", pool_created_at: "2026-12-01T00:00:00Z" },
      Date.parse("2026-12-08T00:00:00Z")
    );

    const radar = computeExitLiquidityRadar(0.0102, rawTraders, cleanSafety);
    expect(radar.verdict).toBe("EARLY");
    expect(radar.winnersHoldingCount).toBe(7);
    expect(radar.priceVsWinnersMultiple).toBeCloseTo(1.13, 2);
  });

  it("overrides verdict to DANGER whenever mint or freeze authority is active", () => {
    const rawTraders = [
      {
        address: "Hold111111111111111111111111111111111111111",
        realized_pnl_usd: "5000",
        average_buy_price_usd: "0.01",
        total_buy_usd: "20000",
        total_buy_token_amount: "2000000",
        total_sell_token_amount: "0",
      },
    ];
    const dangerousSafety = extractContractSafety(
      { mint_authority: "yes", freeze_authority: "no", developer_holding_percentage: "14.5" },
      { locked_liquidity_percentage: "0", pool_created_at: "2026-12-08T15:00:00Z" },
      Date.parse("2026-12-08T16:00:00Z")
    );

    expect(dangerousSafety.mintAuthorityActive).toBe(true);
    expect(dangerousSafety.freezeAuthorityActive).toBe(false);
    expect(dangerousSafety.poolAgeHours).toBeCloseTo(1, 1);
    expect(dangerousSafety.devHoldingPct).toBeCloseTo(14.5, 2);

    const radar = computeExitLiquidityRadar(0.0105, rawTraders, dangerousSafety);
    expect(radar.verdict).toBe("DANGER");
    expect(radar.headline.toLowerCase()).toContain("mint");
  });

  it("parses launchpad graduation details and merges per-token wallet entry basis", () => {
    const safety = extractContractSafety(
      {
        mint_authority: "no",
        freeze_authority: "no",
        developer_holding_percentage: "0.0",
        launchpad_details: { graduation_percentage: 36.4, completed: false },
      },
      { locked_liquidity_percentage: "100.0", pool_created_at: "2026-12-08T12:00:00Z" },
      Date.parse("2026-12-08T16:00:00Z")
    );
    expect(safety.launchpadGraduationPct).toBeCloseTo(36.4, 1);
    expect(safety.launchpadCompleted).toBe(false);
    expect(safety.lockedLiquidityPct).toBeCloseTo(100.0, 1);
    expect(safety.poolAgeHours).toBeCloseTo(4, 1);

    const holdings = [
      {
        mint: "2j5SaS7xy776qCBpyPQbZjyQSAtKiFgrwjfErthnW2ZM",
        symbol: "CLAUDIA",
        name: "Claudia",
        imageUrl: null,
        balance: 10000,
        priceUsd: 0.0128,
        valueUsd: 128,
        priceChange24h: 17.1,
        decimals: 6,
      },
    ];
    const enriched = mergeWalletTokenStats(holdings, [
      {
        address: "2j5SaS7xy776qCBpyPQbZjyQSAtKiFgrwjfErthnW2ZM",
        average_buy_price_usd: "0.0085",
        realized_pnl_usd: "42.5",
        unrealized_pnl_usd: "43.0",
      },
    ]);
    expect(enriched[0].averageBuyPriceUsd).toBeCloseTo(0.0085, 5);
    expect(enriched[0].realizedPnlUsd).toBeCloseTo(42.5, 2);
    expect(enriched[0].unrealizedPnlUsd).toBeCloseTo(43.0, 2);
  });
});
