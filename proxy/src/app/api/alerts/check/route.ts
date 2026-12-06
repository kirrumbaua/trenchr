import { NextRequest, NextResponse } from "next/server";
import { fetchAlertSnapshots } from "@/lib/coingecko";

export const dynamic = "force-dynamic";

export async function POST(req: NextRequest) {
  let body: { mints?: unknown };
  try {
    body = (await req.json()) as { mints?: unknown };
  } catch {
    return NextResponse.json({ error: "Invalid JSON body." }, { status: 400 });
  }

  if (!Array.isArray(body.mints)) {
    return NextResponse.json({ error: "mints must be an array of Solana addresses." }, { status: 400 });
  }

  const mints = body.mints.filter((m): m is string => typeof m === "string");
  if (mints.length === 0) {
    return NextResponse.json({ tokens: {}, updatedAt: new Date().toISOString() });
  }

  try {
    const tokens = await fetchAlertSnapshots(mints);
    return NextResponse.json({
      tokens,
      updatedAt: new Date().toISOString(),
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : "Failed to fetch alert snapshots.";
    return NextResponse.json({ error: message }, { status: 502 });
  }
}
