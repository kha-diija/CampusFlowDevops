import type { ReactNode } from 'react'

export function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className="block space-y-2 text-sm font-medium text-text-secondary">
      <span>{label}</span>
      {children}
    </label>
  )
}
