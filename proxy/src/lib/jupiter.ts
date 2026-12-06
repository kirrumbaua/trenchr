import type { SwapQuotePayload } from "./types";

const JUPITER_BASE = "https://lite-api.jup.ag/swap/v1";

export const SOL_MINT = "So11111111111111111111111111111111111111112";

export async function fetchJupiterQuote(params: {
  inputMint: string;
  outputMint: string;
  amount: string;
  slippageBps?: number;
}): Promise<SwapQuotePayload> {
  const slippageBps = Math.max(10, Math.min(2500, params.slippageBps ?? 50));
  const qs = new URLSearchParams({
    inputMint: params.inputMint,
    outputMint: params.outputMint,
    amount: params.amount,
    slippageBps: String(slippageBps),
  });

  const res = await fetch(`${JUPITER_BASE}/quote?${qs.toString()}`, {
    headers: { Accept: "application/json" },
    cache: "no-store",
  });

  if (!res.ok) {
    const text = await res.text().catch(() => "");
    throw new Error(`Jupiter quote ${res.status}: ${text.slice(0, 180)}`);
  }

  const raw = (await res.json()) as Record<string, unknown>;
  const routePlan = Array.isArray(raw.routePlan)
    ? (raw.routePlan as Array<{ swapInfo?: { label?: string } }>)
    : [];

  const routeLabels = Array.from(
    new Set(
      routePlan
        .map((step) => step.swapInfo?.label?.trim())
        .filter((l): l is string => Boolean(l))
    )
  );

  return {
    inputMint: String(raw.inputMint ?? params.inputMint),
    outputMint: String(raw.outputMint ?? params.outputMint),
    inAmount: String(raw.inAmount ?? params.amount),
    outAmount: String(raw.outAmount ?? "0"),
    priceImpactPct: Number(raw.priceImpactPct ?? 0) * 100,
    slippageBps,
    routeLabels,
    rawQuote: raw,
  };
}

export async function buildJupiterSwapTransaction(params: {
  quoteResponse: Record<string, unknown>;
  userPublicKey: string;
}): Promise<{ swapTransaction: string; lastValidBlockHeight: number }> {
  const res = await fetch(`${JUPITER_BASE}/swap`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify({
      quoteResponse: params.quoteResponse,
      userPublicKey: params.userPublicKey,
      wrapAndUnwrapSol: true,
      dynamicComputeUnitLimit: true,
      prioritizationFeeLamports: "auto",
    }),
    cache: "no-store",
  });

  if (!res.ok) {
    const text = await res.text().catch(() => "");
    throw new Error(`Jupiter swap build ${res.status}: ${text.slice(0, 180)}`);
  }

  const data = (await res.json()) as {
    swapTransaction?: string;
    lastValidBlockHeight?: number;
  };
  if (!data.swapTransaction) {
    throw new Error("Jupiter swap build returned empty swapTransaction.");
  }
  return {
    swapTransaction: data.swapTransaction,
    lastValidBlockHeight: Number(data.lastValidBlockHeight ?? 0),
  };
}
