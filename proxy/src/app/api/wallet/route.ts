import { NextRequest, NextResponse } from "next/server";
import { fetchWalletBalancesAndPnl, isSolanaBase58Address } from "@/lib/coingecko";
import {
  forwardResolveSkr,
  getSolBalanceLamports,
  getWalletSGTMints,
  reverseResolveSkr,
} from "@/lib/solana";
import type { WalletPortfolioPayload } from "@/lib/types";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  let rawAddress = (req.nextUrl.searchParams.get("address") ?? "").trim();
  if (!rawAddress) {
    return NextResponse.json({ error: "Missing address parameter." }, { status: 400 });
  }

  let preResolvedSkr: string | null = null;
  if (rawAddress.toLowerCase().endsWith(".skr")) {
    try {
      const resolved = await forwardResolveSkr(rawAddress);
      if (!resolved) {
        return NextResponse.json({ error: `Domain not found: ${rawAddress}` }, { status: 404 });
      }
      preResolvedSkr = resolved.normalized;
      rawAddress = resolved.owner;
    } catch (err) {
      const message = err instanceof Error ? err.message : "Failed to resolve .skr domain.";
      return NextResponse.json({ error: message }, { status: 400 });
    }
  }

  if (!isSolanaBase58Address(rawAddress)) {
    return NextResponse.json({ error: "Invalid Solana wallet address." }, { status: 400 });
  }

  const [portfolioRes, skrRes, sgtRes, solLamportsRes] = await Promise.allSettled([
    fetchWalletBalancesAndPnl(rawAddress),
    preResolvedSkr ? Promise.resolve(preResolvedSkr) : reverseResolveSkr(rawAddress),
    getWalletSGTMints(rawAddress),
    getSolBalanceLamports(rawAddress, "mainnet"),
  ]);

  const portfolio =
    portfolioRes.status === "fulfilled"
      ? portfolioRes.value
      : {
          totalBalanceUsd: 0,
          realizedPnlUsd: null,
          unrealizedPnlUsd: null,
          totalPnlUsd: null,
          holdings: [],
        };

  // Fallback to native RPC SOL balance when CoinGecko returns 0 holdings on a fresh wallet
  if (
    portfolio.holdings.length === 0 &&
    solLamportsRes.status === "fulfilled" &&
    solLamportsRes.value !== null &&
    solLamportsRes.value > 0
  ) {
    const solUi = solLamportsRes.value / 1e9;
    portfolio.holdings.push({
      mint: "So11111111111111111111111111111111111111112",
      symbol: "SOL",
      name: "Solana",
      imageUrl: "https://coin-images.coingecko.com/coins/images/4128/large/solana.png",
      balance: solUi,
      priceUsd: 0,
      valueUsd: 0,
      priceChange24h: null,
      decimals: 9,
    });
  }

  const sgtMints = sgtRes.status === "fulfilled" ? sgtRes.value : [];
  const payload: WalletPortfolioPayload = {
    address: rawAddress,
    skrDomain: skrRes.status === "fulfilled" ? skrRes.value : null,
    hasSgt: sgtMints.length > 0,
    sgtMints,
    totalBalanceUsd: portfolio.totalBalanceUsd,
    realizedPnlUsd: portfolio.realizedPnlUsd,
    unrealizedPnlUsd: portfolio.unrealizedPnlUsd,
    totalPnlUsd: portfolio.totalPnlUsd,
    holdings: portfolio.holdings,
    updatedAt: new Date().toISOString(),
  };

  return NextResponse.json(payload);
}
