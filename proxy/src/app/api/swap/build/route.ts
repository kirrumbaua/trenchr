import { NextRequest, NextResponse } from "next/server";
import { buildJupiterSwapTransaction } from "@/lib/jupiter";
import { isSolanaBase58Address } from "@/lib/coingecko";

export const dynamic = "force-dynamic";

export async function POST(req: NextRequest) {
  let body: { quoteResponse?: Record<string, unknown>; userPublicKey?: string };
  try {
    body = (await req.json()) as {
      quoteResponse?: Record<string, unknown>;
      userPublicKey?: string;
    };
  } catch {
    return NextResponse.json({ error: "Invalid JSON body." }, { status: 400 });
  }

  if (!body.quoteResponse || typeof body.quoteResponse !== "object") {
    return NextResponse.json({ error: "Missing quoteResponse." }, { status: 400 });
  }
  if (!body.userPublicKey || !isSolanaBase58Address(body.userPublicKey)) {
    return NextResponse.json({ error: "Invalid userPublicKey." }, { status: 400 });
  }

  try {
    const built = await buildJupiterSwapTransaction({
      quoteResponse: body.quoteResponse,
      userPublicKey: body.userPublicKey,
    });
    return NextResponse.json(built);
  } catch (err) {
    const message = err instanceof Error ? err.message : "Failed to build swap transaction.";
    return NextResponse.json({ error: message }, { status: 502 });
  }
}
