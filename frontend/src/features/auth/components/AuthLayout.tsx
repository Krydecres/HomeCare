import type { ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router';
import { HcIcon } from '@/shared/ui/display/HcIcon';

/** Frame shared by WF-S-02 / S-03 / S-04: brand column on desktop, single column on phone (UI-15). */
export function AuthLayout({ title, subtitle, children }: { title: string; subtitle?: string; children: ReactNode }) {
  const { t } = useTranslation();
  return (
    <main id="main" className="flex min-h-screen flex-col bg-hc-background lg:flex-row">
      <aside className="hidden flex-1 flex-col justify-center gap-hc-lg bg-hc-primary p-hc-xl text-hc-on-primary lg:flex">
        <Link to="/" className="flex items-center gap-hc-sm text-hc-on-primary">
          <HcIcon name="home_health" />
          <span className="text-hc-title">{t('app.name')}</span>
        </Link>
        <p className="text-hc-subtitle">{t('app.tagline')}</p>
      </aside>
      <section className="flex flex-1 items-start justify-center p-hc-md md:items-center md:p-hc-xl">
        <div className="flex w-full max-w-hc-content flex-col gap-hc-lg rounded-hc-md border border-hc-border bg-hc-surface p-hc-lg shadow-hc-card">
          <header className="flex flex-col gap-hc-xs">
            <h1 className="text-hc-display">{title}</h1>
            {subtitle && <p className="text-hc-body text-hc-text-secondary">{subtitle}</p>}
          </header>
          {children}
        </div>
      </section>
    </main>
  );
}
