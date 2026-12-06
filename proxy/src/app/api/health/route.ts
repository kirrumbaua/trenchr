import { NextResponse } from "next/server";
import { pingCoinGecko } from "@/lib/coingecko";
import { getSolanaEpochSlot } from "@/lib/solana";

export const dynamic = "force-dynamic";

export async function GET() {
  const [coingeckoOk, solana] = await Promise.all([
    pingCoinGecko(),
    getSolanaEpochSlot("mainnet"),
  ]);

  return NextResponse.json({
    ok: coingeckoOk,
    service: "trenchr-proxy",
    coingeckoProConfigured: Boolean(process.env.COINGECKO_API_KEY?.trim()),
    coingeckoReachable: coingeckoOk,
    solanaMainnet: solana,
    timestamp: new Date().toISOString(),
  });
}
