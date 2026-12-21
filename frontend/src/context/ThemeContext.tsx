/* eslint-disable react-refresh/only-export-components */
import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'

interface ThemeContextValue {
  theme: 'dark' | 'light'
  toggleTheme: () => void
}

const ThemeContext = createContext<ThemeContextValue | undefined>(undefined)
const THEME_MIGRATION_KEY = 'campusflow-theme-migration'
const THEME_MIGRATION_VERSION = 'light-default-v1'

const readInitialTheme = (): 'dark' | 'light' => {
  if (localStorage.getItem(THEME_MIGRATION_KEY) !== THEME_MIGRATION_VERSION) {
    // L'ancienne version persistait « dark » même lorsque l'utilisateur n'avait pas choisi de thème.
    localStorage.setItem('campusflow-theme', 'light')
    localStorage.setItem(THEME_MIGRATION_KEY, THEME_MIGRATION_VERSION)
    return 'light'
  }
  return localStorage.getItem('campusflow-theme') === 'dark' ? 'dark' : 'light'
}

export function ThemeProvider({ children }: { children: ReactNode }) {
  const [theme, setTheme] = useState<'dark' | 'light'>(readInitialTheme)

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('campusflow-theme', theme)
  }, [theme])

  const value = useMemo(
    () => ({
      theme,
      toggleTheme: () => setTheme((current) => (current === 'dark' ? 'light' : 'dark')),
    }),
    [theme],
  )

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>
}

export function useTheme() {
  const context = useContext(ThemeContext)

  if (!context) {
    throw new Error('useTheme must be used within ThemeProvider')
  }

  return context
}
