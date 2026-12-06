export default function HomePage() {
  return (
    <main
      style={{
        minHeight: "100vh",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        padding: "32px 20px",
        background: "#000000",
        color: "#f4f4f5",
      }}
    >
      <div
        style={{
          maxWidth: 460,
          width: "100%",
          border: "1px solid rgba(255,255,255,0.1)",
          borderRadius: 16,
          padding: 28,
          background: "#111113",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 12, marginBottom: 16 }}>
          <img
            src="/icon.png"
            alt="Trenchr"
            width={36}
            height={36}
            style={{ borderRadius: 8, border: "1px solid rgba(255,255,255,0.12)" }}
          />
          <div>
            <h1 style={{ fontSize: 20, fontWeight: 600, letterSpacing: "-0.02em" }}>Trenchr</h1>
            <p style={{ fontSize: 13, color: "#a1a1aa" }}>Solana Seeker API Proxy</p>
          </div>
        </div>
        <p style={{ fontSize: 14, lineHeight: 1.55, color: "#d4d4d8", marginBottom: 18 }}>
          Server-side market data, Jupiter swap routing, .skr domain lookup, and Seeker Genesis
          Token verification for the Trenchr Android app.
        </p>
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            gap: 8,
            fontSize: 12,
            color: "#a1a1aa",
            fontFamily: "monospace",
            borderTop: "1px solid rgba(255,255,255,0.08)",
            paddingTop: 14,
          }}
        >
          <span>GET /api/health</span>
          <span>GET /api/markets?tab=trending|volume|gainers</span>
          <span>GET /api/token?query=BONK&amp;range=24H</span>
          <span>GET /api/swap/quote + POST /api/swap/build</span>
          <span>GET /api/wallet?address=&lt;pubkey|.skr&gt;</span>
          <span>POST /api/alerts/check</span>
        </div>
        <p style={{ marginTop: 16, fontSize: 12, color: "#71717a" }}>Data via CoinGecko API</p>
      </div>
    </main>
  );
}
