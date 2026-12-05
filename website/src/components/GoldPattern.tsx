import { useEffect, useId, useRef } from 'react'

/** A soft gold glow with two thin rings behind the phones. Pure SVG, static. */
export function GoldRosette({ className = '' }: { className?: string }) {
  const glow = useId()
  return (
    <svg className={className} viewBox="0 0 400 400" aria-hidden="true">
      <defs>
        <radialGradient id={glow}>
          <stop offset="0" stopColor="currentColor" stopOpacity={0.4} />
          <stop offset="1" stopColor="currentColor" stopOpacity={0} />
        </radialGradient>
      </defs>
      <circle cx={200} cy={200} r={176} fill={`url(#${glow})`} />
      <g fill="none" stroke="currentColor">
        <circle cx={200} cy={200} r={192} strokeWidth={1.4} />
        <circle cx={200} cy={200} r={180} strokeWidth={0.6} />
      </g>
    </svg>
  )
}

/** A small repeating gold motif for section backgrounds, as a CSS background image. */
const tile = `<svg xmlns="http://www.w3.org/2000/svg" width="56" height="56" viewBox="0 0 56 56"><g fill="none" stroke="#c9a23a" stroke-width=".8"><path d="M28 6 50 28 28 50 6 28z"/><circle cx="28" cy="28" r="3"/></g><g fill="#c9a23a"><circle cx="0" cy="0" r="1.4"/><circle cx="56" cy="0" r="1.4"/><circle cx="0" cy="56" r="1.4"/><circle cx="56" cy="56" r="1.4"/></g></svg>`
export const goldTile = `url("data:image/svg+xml,${encodeURIComponent(tile)}")`

/**
 * Sets --mx / --my (-0.5..0.5, pointer position in the element) on the returned ref's element,
 * so CSS can drift a background with the mouse. Mouse only; off with reduced motion.
 */
export function usePointerShift<T extends HTMLElement>() {
  const ref = useRef<T>(null)
  useEffect(() => {
    const el = ref.current
    if (!el || !matchMedia('(pointer: fine)').matches || matchMedia('(prefers-reduced-motion: reduce)').matches) return
    let frame = 0
    let x = 0
    let y = 0
    const apply = () => {
      frame = 0
      el.style.setProperty('--mx', x.toFixed(3))
      el.style.setProperty('--my', y.toFixed(3))
    }
    const onMove = (e: PointerEvent) => {
      const r = el.getBoundingClientRect()
      x = (e.clientX - r.left) / r.width - 0.5
      y = (e.clientY - r.top) / r.height - 0.5
      if (!frame) frame = requestAnimationFrame(apply)
    }
    el.addEventListener('pointermove', onMove)
    return () => {
      el.removeEventListener('pointermove', onMove)
      cancelAnimationFrame(frame)
    }
  }, [])
  return ref
}
