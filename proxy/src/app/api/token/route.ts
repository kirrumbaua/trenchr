import { NextRequest, NextResponse } from "next/server";
import { fetchTokenDetail } from "@/lib/coingecko";
import type { ChartRange } from "@/lib/types";

export const dynamic = "force-dynamic";

const ALLOWED_RANGES = new Set<ChartRange>(["1H", "24H", "7D", "30D"]);

export async function GET(req: NextRequest) {
  const query = (req.nextUrl.searchParams.get("query") ?? "").trim();
  const rawRange = (req.nextUrl.searchParams.get("range") ?? "24H").toUpperCase() as ChartRange;
  const poolHint = (req.nextUrl.searchParams.get("pool") ?? "").trim() || undefined;
  const range: ChartRange = ALLOWED_RANGES.has(rawRange) ? rawRange : "24H";

  if (!query) {
    return NextResponse.json({ error: "Missing query parameter." }, { status: 400 });
  }

  try {
    const detail = await fetchTokenDetail(query, range, poolHint);
    return NextResponse.json(detail, {
      headers: {
        "Cache-Control": "public, s-maxage=15, stale-while-revalidate=45",
        "CDN-Cache-Control": "public, s-maxage=15, stale-while-revalidate=45",
        "Vercel-CDN-Cache-Control": "public, s-maxage=15, stale-while-revalidate=45",
      },
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : "Token lookup failed.";
    const status = message.includes("not found") ? 404 : 502;
    return NextResponse.json({ error: message }, { status });
  }
}
