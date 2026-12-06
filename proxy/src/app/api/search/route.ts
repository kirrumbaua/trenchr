import { NextRequest, NextResponse } from "next/server";
import { searchSolanaTokens } from "@/lib/coingecko";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  const q = (req.nextUrl.searchParams.get("q") ?? "").trim();
  if (!q) {
    return NextResponse.json({ query: "", tokens: [] });
  }

  try {
    const tokens = await searchSolanaTokens(q);
    return NextResponse.json({
      query: q,
      count: tokens.length,
      tokens,
      updatedAt: new Date().toISOString(),
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : "Search failed.";
    return NextResponse.json({ error: message }, { status: 502 });
  }
}
