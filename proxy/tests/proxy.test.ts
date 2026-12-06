import { describe, expect, it } from "vitest";
import {
  isSolanaBase58Address,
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
