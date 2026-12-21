import type { ReactNode } from 'react'
import { X } from 'lucide-react'
import { cn } from '@/lib/utils'

export function Modal({ isOpen, title, onClose, children, className }: { isOpen: boolean; title?: string; onClose: () => void; children: ReactNode; className?: string }) {
  if (!isOpen) return null

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 sm:p-6">
      {/* Hauteur limitée à l'écran : l'en-tête reste fixe, le contenu défile */}
      <div className={cn('flex max-h-[90vh] w-full max-w-lg flex-col rounded-2xl border border-border bg-[#0B0B0B] shadow-soft', className)}>
        <div className="flex shrink-0 items-center justify-between px-6 pb-4 pt-6">
          {title && <h3 className="text-lg font-semibold text-text-primary">{title}</h3>}
          <button type="button" onClick={onClose} className="rounded-full p-2 text-text-secondary hover:bg-white/5 hover:text-text-primary" aria-label="Fermer">
            <X className="h-4 w-4" />
          </button>
        </div>
        <div className="min-h-0 flex-1 overflow-y-auto px-6 pb-6">{children}</div>
      </div>
    </div>
  )
}
