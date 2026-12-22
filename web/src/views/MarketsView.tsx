import { useState } from 'react';
import { Plus, RefreshCw, Search, Trash2 } from 'lucide-react';
import type { WatchlistItem } from '../types/api';
import { formatCompactNumber, formatInr, formatPercent } from '../utils/format';
import { MiniSparkline } from '../components/MiniSparkline';

const NSE_UNIVERSE = [
  'RELIANCE', 'TCS', 'INFY', 'HDFCBANK', 'ICICIBANK', 'TATAMOTORS',
  'BHARTIARTL', 'LT', 'SBIN', 'BAJFINANCE', 'TITAN', 'SUNPHARMA',
  'TRENT', 'HAL', 'BEL', 'NTPC', 'POWERGRID', 'ONGC',
  'M&M', 'COALINDIA', 'ASIANPAINT', 'ITC', 'AXISBANK', 'KOTAKBANK',
  'MARUTI', 'HCLTECH', 'ULTRACEMCO', 'WIPRO', 'JSWSTEEL', 'NESTLEIND',
  'DIVISLAB', 'ZOMATO', 'VBL', 'JIOFIN', 'BAJAJ-AUTO',
];

interface MarketsViewProps {
  watchlist: WatchlistItem[];
  loading: boolean;
  onRefresh: () => void;
  onAddSymbol: (symbol: string) => void;
  onRemoveSymbol: (symbol: string) => void;
  onSelectStock: (symbol: string) => void;
}

export function MarketsView({
  watchlist,
  loading,
  onRefresh,
  onAddSymbol,
  onRemoveSymbol,
  onSelectStock,
}: MarketsViewProps) {
  const [query, setQuery] = useState('');
  const [customSymbol, setCustomSymbol] = useState('');

  const watchedSet = new Set(watchlist.map((w) => w.symbol.toUpperCase()));
  const quickAddPool = NSE_UNIVERSE.filter((sym) => !watchedSet.has(sym));

  const filtered = watchlist.filter((item) => {
    const q = query.trim().toLowerCase();
    if (!q) return true;
    return (
      item.symbol.toLowerCase().includes(q) ||
      item.companyName.toLowerCase().includes(q) ||
      (item.sector ?? '').toLowerCase().includes(q)
    );
  });

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      {/* Search + Custom Symbol Add */}
      <div
        className="cyber-card"
        style={{ display: 'flex', flexWrap: 'wrap', gap: 12, alignItems: 'center', justifyContent: 'space-between' }}
      >
        <div style={{ position: 'relative', flex: '1 1 280px' }}>
          <Search
            size={15}
            color="var(--text-muted)"
            style={{ position: 'absolute', left: 12, top: '50%', transform: 'translateY(-50%)' }}
          />
          <input
            className="cyber-input"
            style={{ paddingLeft: 36 }}
            placeholder="Filter watchlist by symbol, company, or sector..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            const sym = customSymbol.trim().toUpperCase();
            if (sym) {
              onSelectStock(sym);
              setCustomSymbol('');
            }
          }}
          style={{ display: 'flex', gap: 8, alignItems: 'center' }}
        >
          <input
            className="cyber-input"
            style={{ width: 170 }}
            placeholder="Analyze any NSE symbol..."
            value={customSymbol}
            onChange={(e) => setCustomSymbol(e.target.value)}
          />
          <button type="submit" className="btn-primary">
            Inspect
          </button>
          <button type="button" className="btn-ghost" onClick={onRefresh} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </form>
      </div>

      {/* Quick Add Chips */}
      {quickAddPool.length > 0 && (
        <div className="cyber-card" style={{ padding: '14px 18px' }}>
          <div className="card-label" style={{ marginBottom: 10 }}>
            Quick Add from 35+ NSE Universe
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            {quickAddPool.slice(0, 18).map((sym) => (
              <button
                key={sym}
                type="button"
                className="btn-ghost"
                style={{ padding: '5px 10px', fontSize: 11 }}
                onClick={() => onAddSymbol(sym)}
              >
                <Plus size={12} color="#00f5a0" /> {sym}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Watchlist Table */}
      <div className="cyber-card" style={{ padding: 0, overflow: 'hidden' }}>
        <div
          style={{
            padding: '14px 18px',
            borderBottom: '1px solid var(--border-subtle)',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
          }}
        >
          <span className="card-label">Tracked NSE Equities ({filtered.length})</span>
          <span style={{ fontSize: 11, color: 'var(--text-muted)' }}>Click a row to open chart & fundamentals</span>
        </div>

        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>
            <thead>
              <tr style={{ borderBottom: '1px solid var(--border-subtle)', color: 'var(--text-muted)', fontSize: 11 }}>
                <th style={{ textAlign: 'left', padding: '10px 18px' }}>SYMBOL</th>
                <th style={{ textAlign: 'left', padding: '10px 12px' }}>SECTOR</th>
                <th style={{ textAlign: 'right', padding: '10px 12px' }}>CMP</th>
                <th style={{ textAlign: 'right', padding: '10px 12px' }}>CHANGE</th>
                <th style={{ textAlign: 'right', padding: '10px 12px' }}>DAY RANGE</th>
                <th style={{ textAlign: 'right', padding: '10px 12px' }}>VOLUME</th>
                <th style={{ textAlign: 'center', padding: '10px 12px' }}>TREND</th>
                <th style={{ textAlign: 'right', padding: '10px 18px' }}>ACTION</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((item) => {
                const pos = item.change >= 0;
                const color = pos ? '#00f5a0' : '#ff4961';
                const spark = pos ? [10, 12, 11, 14, 16, 18] : [18, 16, 15, 16, 13, 11];
                return (
                  <tr
                    key={item.id}
                    onClick={() => onSelectStock(item.symbol)}
                    style={{
                      borderBottom: '1px solid var(--border-subtle)',
                      cursor: 'pointer',
                    }}
                    onMouseEnter={(e) => {
                      e.currentTarget.style.background = 'rgba(255,255,255,0.03)';
                    }}
                    onMouseLeave={(e) => {
                      e.currentTarget.style.background = 'transparent';
                    }}
                  >
                    <td style={{ padding: '12px 18px' }}>
                      <div style={{ fontWeight: 800 }}>{item.symbol}</div>
                      <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>{item.companyName}</div>
                    </td>
                    <td style={{ padding: '12px' }}>
                      <span className="pill pill-cyan">{item.sector || 'Equities'}</span>
                    </td>
                    <td className="mono" style={{ padding: '12px', textAlign: 'right', fontWeight: 700 }}>
                      {formatInr(item.cmp)}
                    </td>
                    <td style={{ padding: '12px', textAlign: 'right' }}>
                      <span className={`pill ${pos ? 'pill-green' : 'pill-red'}`}>
                        {formatPercent(item.changePercent)}
                      </span>
                    </td>
                    <td className="mono" style={{ padding: '12px', textAlign: 'right', fontSize: 11, color: 'var(--text-secondary)' }}>
                      {formatInr(item.dayLow, 0)} – {formatInr(item.dayHigh, 0)}
                    </td>
                    <td className="mono" style={{ padding: '12px', textAlign: 'right', color: 'var(--text-secondary)' }}>
                      {formatCompactNumber(item.volume)}
                    </td>
                    <td style={{ padding: '12px', textAlign: 'center' }}>
                      <div style={{ display: 'inline-block' }}>
                        <MiniSparkline data={spark} color={color} width={64} height={22} showFill={false} />
                      </div>
                    </td>
                    <td style={{ padding: '12px 18px', textAlign: 'right' }}>
                      <button
                        type="button"
                        className="btn-ghost"
                        style={{ padding: '6px 8px' }}
                        onClick={(e) => {
                          e.stopPropagation();
                          onRemoveSymbol(item.symbol);
                        }}
                        title={`Remove ${item.symbol}`}
                      >
                        <Trash2 size={14} color="var(--text-muted)" />
                      </button>
                    </td>
                  </tr>
                );
              })}
              {filtered.length === 0 && (
                <tr>
                  <td colSpan={8} style={{ padding: 28, textAlign: 'center', color: 'var(--text-secondary)' }}>
                    No watched equities match your search.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
