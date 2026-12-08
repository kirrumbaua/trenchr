export type MarketTab = "trending" | "volume" | "gainers";
export type ChartRange = "1H" | "24H" | "7D" | "30D";

export interface MarketToken {
  mint: string;
  poolAddress: string;
  symbol: string;
  name: string;
  imageUrl: string | null;
  dexName: string;
  priceUsd: number;
  priceChange5m: number | null;
  priceChange1h: number | null;
  priceChange24h: number | null;
  volume24hUsd: number;
  liquidityUsd: number;
  fdvUsd: number | null;
  marketCapUsd: number | null;
  buys24h: number;
  sells24h: number;
  buyRatio: number; // 0..1
  sparkline: number[];
  coingeckoCoinId: string | null;
  decimals: number;
}

export interface OhlcvCandle {
  ts: number; // unix epoch seconds
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
}

export interface TopHolder {
  rank: number;
  address: string;
  label: string | null;
  percentage: number;
  valueUsd: number | null;
}

export interface TopTrader {
  address: string;
  realizedPnlUsd: number;
  unrealizedPnlUsd: number | null;
  totalBuyUsd: number;
  totalSellUsd: number;
  buyCount: number;
  sellCount: number;
  averageBuyPriceUsd?: number | null;
  stillHolding?: boolean;
}

export type ExitVerdict = "EARLY" | "MIXED" | "CROWDED" | "DANGER";

export interface ExitLiquidityRadar {
  verdict: ExitVerdict;
  headline: string;
  tradersAnalyzed: number;
  winnersHoldingCount: number;
  winnersExitedCount: number;
  winnersAvgEntryUsd: number | null;
  priceVsWinnersMultiple: number | null;
}

export interface ContractSafety {
  mintAuthorityActive: boolean | null;
  freezeAuthorityActive: boolean | null;
  lockedLiquidityPct: number | null;
  poolCreatedAt: string | null;
  poolAgeHours: number | null;
  devHoldingPct: number | null;
  launchpadGraduationPct: number | null;
  launchpadCompleted: boolean | null;
}

export interface PoolTrade {
  txHash: string;
  timestamp: string;
  kind: "buy" | "sell";
  volumeUsd: number;
  traderAddress: string;
}

export interface TokenInsight {
  title: string;
  description: string;
  postedAt: string;
  isTokenSpecific: boolean;
}

export interface TokenDetailPayload {
  token: MarketToken;
  range: ChartRange;
  candles: OhlcvCandle[];
  top10HolderPct: number | null;
  topHolders: TopHolder[];
  holderCount: number | null;
  holderDelta7dPct: number | null;
  topTraders: TopTrader[];
  recentWhaleTrades: PoolTrade[];
  insights: TokenInsight[];
  gtScore: number | null;
  exitRadar: ExitLiquidityRadar;
  safety: ContractSafety;
  updatedAt: string;
}

export interface SwapQuotePayload {
  inputMint: string;
  outputMint: string;
  inAmount: string;
  outAmount: string;
  priceImpactPct: number;
  slippageBps: number;
  routeLabels: string[];
  rawQuote: Record<string, unknown>;
}

export interface WalletHolding {
  mint: string;
  symbol: string;
  name: string;
  imageUrl: string | null;
  balance: number;
  priceUsd: number;
  valueUsd: number;
  priceChange24h: number | null;
  decimals: number;
  averageBuyPriceUsd?: number | null;
  realizedPnlUsd?: number | null;
  unrealizedPnlUsd?: number | null;
}

export interface WalletPortfolioPayload {
  address: string;
  skrDomain: string | null;
  hasSgt: boolean;
  sgtMints: string[];
  totalBalanceUsd: number;
  realizedPnlUsd: number | null;
  unrealizedPnlUsd: number | null;
  totalPnlUsd: number | null;
  holdings: WalletHolding[];
  updatedAt: string;
}

export interface AlertTokenSnapshot {
  mint: string;
  symbol: string;
  name: string;
  imageUrl: string | null;
  priceUsd: number;
  priceChange24h: number | null;
  liquidityUsd: number;
}
