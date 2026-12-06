export const metadata = {
  title: "Terms & License - Trenchr",
  description: "Terms of use and open-source license for Trenchr.",
};

export default function TermsPage() {
  return (
    <main
      style={{
        minHeight: "100vh",
        background: "#000000",
        color: "#f4f4f5",
        padding: "40px 20px",
        display: "flex",
        justifyContent: "center",
      }}
    >
      <article style={{ maxWidth: 640, width: "100%", lineHeight: 1.65 }}>
        <h1 style={{ fontSize: 26, fontWeight: 600, marginBottom: 8 }}>Trenchr Terms &amp; License</h1>
        <p style={{ fontSize: 13, color: "#71717a", marginBottom: 24 }}>
          Last updated: December 6, 2026 | Publisher: kakarot.sh
        </p>

        <p style={{ fontSize: 14, color: "#d4d4d8", marginBottom: 16 }}>
          Trenchr is provided as open-source market data and non-custodial Solana transaction
          routing software under the MIT License. Market data is supplied via CoinGecko API and swap
          quotes via Jupiter.
        </p>

        <p style={{ fontSize: 14, color: "#d4d4d8", marginBottom: 16 }}>
          Trenchr does not provide financial, investment, or trading advice. On-chain token trading
          carries high volatility and liquidity risk. You remain solely responsible for reviewing
          and signing every transaction inside your wallet.
        </p>

        <p style={{ fontSize: 14, color: "#d4d4d8" }}>
          Source code: https://github.com/kirrumbaua/trenchr
        </p>
      </article>
    </main>
  );
}
