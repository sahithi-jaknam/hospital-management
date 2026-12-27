/** Shared look for recharts. Use colors in this order; it is checked for color-blind readers. */
export const chartColors = [1, 2, 3, 4, 5].map((n) => `var(--chart-${n})`)

const tick = { fill: 'var(--text-muted)', fontSize: 12 }

export const xAxisProps = { tick, tickLine: false, axisLine: { stroke: 'var(--border)' } }
export const yAxisProps = { tick, tickLine: false, axisLine: false, allowDecimals: false, width: 32 }
export const gridProps = { vertical: false, stroke: 'var(--border)' }
export const barProps = { maxBarSize: 24, radius: [4, 4, 0, 0] }
export const tooltipProps = {
  cursor: { fill: 'var(--teal-50)' },
  contentStyle: {
    border: '1px solid var(--border)',
    borderRadius: 12,
    boxShadow: 'var(--shadow-md)',
    fontSize: 13,
  },
  labelStyle: { color: 'var(--text-muted)' },
  itemStyle: { color: 'var(--text)', fontWeight: 600 },
}
