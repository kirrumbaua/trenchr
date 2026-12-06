import { NextRequest, NextResponse } from "next/server";
import { fetchMarkets } from "@/lib/coingecko";
import type { MarketTab } from "@/lib/types";

export const dynamic = "force-dynamic";

const ALLOWED_TABS = new Set<MarketTab>(["trending", "volume", "gainers"]);

export async function GET(req: NextRequest) {
  const rawTab = (req.nextUrl.searchParams.get("tab") ?? "trending").toLowerCase() as MarketTab;
  const tab: MarketTab = ALLOWED_TABS.has(rawTab) ? rawTab : "trending";

  try {
    const tokens = await fetchMarkets(tab);
    return NextResponse.json(
      {
        tab,
        count: tokens.length,
        tokens,
        updatedAt: new Date().toISOString(),
      },
      {
        headers: {
          "Cache-Control": "public, s-maxage=20, stale-while-revalidate=60",
          "CDN-Cache-Control": "public, s-maxage=20, stale-while-revalidate=60",
          "Vercel-CDN-Cache-Control": "public, s-maxage=20, stale-while-revalidate=60",
        },
      }
    );
  } catch (err) {
    const message = err instanceof Error ? err.message : "Failed to load Solana markets.";
    return NextResponse.json({ error: message }, { status: 502 });
  }
}
