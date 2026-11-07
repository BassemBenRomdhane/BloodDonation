// Dependency-free SVG chart: bars = requests published per day, line = requests fulfilled per day.
export default function TimelineChart({ points }) {
  if (!points?.length) return null
  const W = 640, H = 220, L = 34, R = 10, T = 14, B = 28
  const iw = W - L - R, ih = H - T - B
  const max = Math.max(1, ...points.map((p) => Math.max(p.published, p.fulfilled)))
  const step = iw / points.length
  const x = (i) => L + step * i + step / 2
  const y = (v) => T + ih - (v / max) * ih
  const ticks = [0, Math.ceil(max / 2), max].filter((v, i, a) => a.indexOf(v) === i)
  const label = (d) => new Date(d + 'T00:00:00').toLocaleDateString('en-GB', { day: '2-digit', month: 'short' })
  const every = Math.ceil(points.length / 6)
  const line = points.map((p, i) => `${i ? 'L' : 'M'}${x(i).toFixed(1)},${y(p.fulfilled).toFixed(1)}`).join(' ')
  const total = points.reduce((s, p) => s + p.published, 0)

  return (
    <figure className="chart">
      <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label={`Blood requests per day, ${total} published in total`}>
        {ticks.map((t) => (
          <g key={t}>
            <line x1={L} x2={W - R} y1={y(t)} y2={y(t)} className="grid" />
            <text x={L - 6} y={y(t) + 4} textAnchor="end" className="axis">{t}</text>
          </g>
        ))}
        {points.map((p, i) => (
          <g key={p.date}>
            <rect x={x(i) - Math.max(1.5, step * 0.32)} width={Math.max(3, step * 0.64)} y={y(p.published)} height={ih - (y(p.published) - T)} rx="2" className="bar-pub">
              <title>{`${label(p.date)}: ${p.published} published, ${p.fulfilled} fulfilled, ${p.cancelled} cancelled`}</title>
            </rect>
            {i % every === 0 && <text x={x(i)} y={H - 8} textAnchor="middle" className="axis">{label(p.date)}</text>}
          </g>
        ))}
        <path d={line} className="line-ful" />
        {points.map((p, i) => p.fulfilled > 0 && <circle key={p.date} cx={x(i)} cy={y(p.fulfilled)} r="3" className="dot-ful" />)}
      </svg>
      <figcaption className="legend">
        <span><i className="sw pub" /> Published</span>
        <span><i className="sw ful" /> Fulfilled</span>
        <span className="muted small">{total} published in this period</span>
      </figcaption>
    </figure>
  )
}
