import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Trenchr",
  description: "Live Solana runners, interactive charts, push alerts, and one-tap swaps on Solana Seeker.",
  icons: {
    icon: "/icon.png",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
