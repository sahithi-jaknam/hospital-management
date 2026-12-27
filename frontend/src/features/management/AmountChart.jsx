import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { barProps, chartColors, gridProps, tooltipProps, xAxisProps, yAxisProps } from '../../lib/chartTheme.js'

const ROW_HEIGHT = 44
const AXIS_HEIGHT = 40

const shorten = (text) => (text.length > 18 ? `${text.slice(0, 17)}…` : text)

/** Horizontal bars, so long names stay readable. format: how to show an amount, on the axis and in the tooltip */
export default function AmountChart({ rows, nameKey, valueKey, label, format = String }) {
  return (
    <div role="img" aria-label={`${label}. ${rows.map((r) => `${r[nameKey]}: ${format(r[valueKey])}`).join(', ')}`}>
      <ResponsiveContainer width="100%" height={rows.length * ROW_HEIGHT + AXIS_HEIGHT}>
        <BarChart data={rows} layout="vertical" margin={{ top: 0, right: 24, bottom: 0, left: 0 }}>
          <CartesianGrid {...gridProps} vertical horizontal={false} />
          <XAxis type="number" allowDecimals={false} tickCount={4} tickFormatter={format} {...xAxisProps} />
          <YAxis type="category" dataKey={nameKey} {...yAxisProps} width={128} interval={0} tickFormatter={shorten} />
          <Tooltip {...tooltipProps} formatter={(value) => format(value)} />
          <Bar dataKey={valueKey} name={label} fill={chartColors[0]} {...barProps} radius={[0, 4, 4, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
