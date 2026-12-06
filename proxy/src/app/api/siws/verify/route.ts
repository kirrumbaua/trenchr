import { NextRequest, NextResponse } from "next/server";
import { consumeChallengeToken, verifySiwsSignature } from "@/lib/siws";
import { getWalletSGTMints, reverseResolveSkr } from "@/lib/solana";

export const dynamic = "force-dynamic";

export async function POST(req: NextRequest) {
  let body: {
    token?: string;
    nonce?: string;
    address?: string;
    signature?: number[];
    signedMessage?: number[];
  };

  try {
    body = (await req.json()) as typeof body;
  } catch {
    return NextResponse.json({ error: "Invalid JSON body." }, { status: 400 });
  }

  if (!body.token || !body.nonce || !body.address) {
    return NextResponse.json({ error: "Missing required verification fields." }, { status: 400 });
  }

  try {
    const issued = consumeChallengeToken(body.token, body.nonce);
    const verified = verifySiwsSignature(issued, {
      address: body.address,
      signature: body.signature,
      signedMessage: body.signedMessage,
    });

    if (!verified) {
      return NextResponse.json({ error: "Invalid SIWS signature." }, { status: 401 });
    }

    const [sgtRes, skrRes] = await Promise.allSettled([
      getWalletSGTMints(body.address),
      reverseResolveSkr(body.address),
    ]);

    const sgtMints = sgtRes.status === "fulfilled" ? sgtRes.value : [];
    const skrDomain = skrRes.status === "fulfilled" ? skrRes.value : null;

    return NextResponse.json({
      verified: true,
      address: body.address,
      hasSgt: sgtMints.length > 0,
      sgtMints,
      skrDomain,
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : "Verification failed.";
    return NextResponse.json({ error: message }, { status: 401 });
  }
}
