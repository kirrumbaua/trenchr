import { NextRequest, NextResponse } from "next/server";
import { fetchJupiterQuote, SOL_MINT } from "@/lib/jupiter";
import { isSolanaBase58Address } from "@/lib/coingecko";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  const inputMint = (req.nextUrl.searchParams.get("inputMint") ?? SOL_MINT).trim();
  const outputMint = (req.nextUrl.searchParams.get("outputMint") ?? "").trim();
  const amount = (req.nextUrl.searchParams.get("amount") ?? "").trim();
  const slippageBps = Number(req.nextUrl.searchParams.get("slippageBps") ?? "50");

  if (!isSolanaBase58Address(inputMint) || !isSolanaBase58Address(outputMint)) {
    return NextResponse.json({ error: "Invalid Solana mint address." }, { status: 400 });
  }
  if (!/^\d+$/.test(amount) || Number(amount) <= 0) {
    return NextResponse.json({ error: "Amount must be a positive integer in base units." }, { status: 400 });
  }

  try {
    const quote = await fetchJupiterQuote({
      inputMint,
      outputMint,
      amount,
      slippageBps: Number.isFinite(slippageBps) ? slippageBps : 50,
    });
    return NextResponse.json(quote);
  } catch (err) {
    const message = err instanceof Error ? err.message : "Failed to fetch swap quote.";
    return NextResponse.json({ error: message }, { status: 502 });
  }
}
