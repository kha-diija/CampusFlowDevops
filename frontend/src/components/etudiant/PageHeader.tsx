export function PageHeader({ eyebrow, title, subtitle }: { eyebrow: string; title: string; subtitle: string }) {
  return (
    <header className="mb-6">
      <p className="text-[10px] font-medium uppercase tracking-[0.2em] text-text-secondary">{eyebrow}</p>
      <h1 className="mt-2 text-2xl font-extrabold text-text-primary">{title}</h1>
      <p className="mt-2 text-sm text-text-secondary">{subtitle}</p>
    </header>
  )
}
