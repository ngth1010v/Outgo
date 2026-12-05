/**
 * The gold guilloche rosette of the Play feature graphic: a ring of circles whose centres walk
 * around a smaller circle, plus two plain rings. Pure SVG, no image request.
 */
export function GoldRosette({ className = '' }: { className?: string }) {
  const n = 36
  const circles = Array.from({ length: n }, (_, i) => {
    const a = (i / n) * Math.PI * 2
    return <circle key={i} cx={200 + Math.cos(a) * 46} cy={200 + Math.sin(a) * 46} r={132} />
  })
  return (
    <svg className={className} viewBox="0 0 400 400" aria-hidden="true">
      <g fill="none" stroke="currentColor" strokeWidth={0.5}>
        {circles}
      </g>
      <g fill="none" stroke="currentColor">
        <circle cx={200} cy={200} r={192} strokeWidth={1.4} />
        <circle cx={200} cy={200} r={182} strokeWidth={0.6} />
      </g>
    </svg>
  )
}

/** A small repeating gold motif for the whole Home background, as a CSS background image. */
const tile = `<svg xmlns="http://www.w3.org/2000/svg" width="56" height="56" viewBox="0 0 56 56"><g fill="none" stroke="#c9a23a" stroke-width=".8"><path d="M28 6 50 28 28 50 6 28z"/><circle cx="28" cy="28" r="3"/></g><g fill="#c9a23a"><circle cx="0" cy="0" r="1.4"/><circle cx="56" cy="0" r="1.4"/><circle cx="0" cy="56" r="1.4"/><circle cx="56" cy="56" r="1.4"/></g></svg>`
export const goldTile = `url("data:image/svg+xml,${encodeURIComponent(tile)}")`
