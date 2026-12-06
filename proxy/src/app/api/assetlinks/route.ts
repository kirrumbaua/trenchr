export const dynamic = "force-dynamic";

const ASSETLINKS_BODY = JSON.stringify(
  [
    {
      relation: ["delegate_permission/common.handle_all_urls"],
      target: {
        namespace: "android_app",
        package_name: "sh.kakarot.trenchr",
        sha256_cert_fingerprints: [
          "80:DC:8A:56:7D:C5:AC:D4:D9:32:B3:46:A5:05:47:F6:FC:9D:EF:E1:1C:89:4C:A5:E4:E2:AA:9E:0B:D3:59:56",
        ],
      },
    },
  ],
  null,
  2
);

// Solana Mobile URISourceVerifier checks `"application/json".equals(contentType)` literally,
// rejecting `application/json; charset=utf-8` from static file servers.
export function GET(): Response {
  return new Response(ASSETLINKS_BODY, {
    status: 200,
    headers: {
      "Content-Type": "application/json",
      "Cache-Control": "public, max-age=3600",
      "CDN-Cache-Control": "public, s-maxage=3600",
      "Vercel-CDN-Cache-Control": "public, s-maxage=3600",
    },
  });
}
