export const metadata = {
  title: "Privacy Policy - Trenchr",
  description: "Privacy policy for the Trenchr Solana Seeker mobile app.",
};

export default function PrivacyPage() {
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
        <h1 style={{ fontSize: 26, fontWeight: 600, marginBottom: 8 }}>Trenchr Privacy Policy</h1>
        <p style={{ fontSize: 13, color: "#71717a", marginBottom: 24 }}>
          Last updated: December 6, 2026 | Publisher: kakarot.sh
        </p>

        <h2 style={{ fontSize: 16, fontWeight: 600, marginTop: 22, marginBottom: 8 }}>
          1. On-Device Processing First
        </h2>
        <p style={{ fontSize: 14, color: "#d4d4d8" }}>
          Trenchr processes shared screenshots and images strictly on-device using Google ML Kit
          text recognition to extract public Solana token tickers or contract addresses. Shared
          images are never uploaded to Trenchr servers or stored remotely.
        </p>

        <h2 style={{ fontSize: 16, fontWeight: 600, marginTop: 22, marginBottom: 8 }}>
          2. Wallet Keys &amp; Transactions
        </h2>
        <p style={{ fontSize: 14, color: "#d4d4d8" }}>
          Trenchr is non-custodial. Private keys never leave your Solana Seeker Seed Vault or
          installed Mobile Wallet Adapter wallet app. Trenchr only receives your public Solana
          address when you explicitly authorize a wallet connection.
        </p>

        <h2 style={{ fontSize: 16, fontWeight: 600, marginTop: 22, marginBottom: 8 }}>
          3. Public Blockchain &amp; Market Queries
        </h2>
        <p style={{ fontSize: 14, color: "#d4d4d8" }}>
          To display live token prices, charts, liquidity depth, Jupiter swap quotes, .skr domains,
          Seeker Genesis Token verification, and wallet balances, Trenchr sends public token mints
          and public wallet addresses to our API proxy, which fetches data from CoinGecko API,
          Jupiter, and public Solana RPC nodes. No personal identifiers, ad IDs, or tracking cookies
          are collected or sold.
        </p>

        <h2 style={{ fontSize: 16, fontWeight: 600, marginTop: 22, marginBottom: 8 }}>
          4. Local Device Storage
        </h2>
        <p style={{ fontSize: 14, color: "#d4d4d8" }}>
          Price alerts, home-screen widget pins, and market cache snapshots are stored locally on
          your device in Android SharedPreferences and cleared when you uninstall the app.
        </p>

        <h2 style={{ fontSize: 16, fontWeight: 600, marginTop: 22, marginBottom: 8 }}>
          5. Contact
        </h2>
        <p style={{ fontSize: 14, color: "#d4d4d8" }}>
          Support and privacy inquiries: https://github.com/kirrumbaua/trenchr/issues or @0xkakarotsh
          on X.
        </p>
      </article>
    </main>
  );
}
