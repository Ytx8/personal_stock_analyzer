export function formatInr(value: number, decimals = 2): string {
  const absVal = Math.abs(value);
  const formatted = absVal.toLocaleString('en-IN', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  });
  return `${value < 0 ? '-' : ''}₹${formatted}`;
}

export function formatSignedInr(value: number, decimals = 2): string {
  if (value > 0) return `+${formatInr(value, decimals)}`;
  return formatInr(value, decimals);
}

export function formatPercent(value: number, signed = true): string {
  const prefix = signed && value > 0 ? '+' : '';
  return `${prefix}${value.toFixed(2)}%`;
}

export function formatCompactNumber(value: number): string {
  if (value >= 1e7) return `${(value / 1e7).toFixed(2)} Cr`;
  if (value >= 1e5) return `${(value / 1e5).toFixed(2)} L`;
  return value.toLocaleString('en-IN');
}

export function formatShortDate(ts: number, includeTime = false): string {
  const d = new Date(ts);
  if (includeTime) {
    return d.toLocaleString('en-IN', {
      day: '2-digit',
      month: 'short',
      hour: '2-digit',
      minute: '2-digit',
    });
  }
  return d.toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
  });
}
