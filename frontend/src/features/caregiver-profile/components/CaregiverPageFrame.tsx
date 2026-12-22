import type { ReactNode } from 'react';
import { HcPageHeader } from '@/shared/ui/navigation/HcPageHeader';

export function CaregiverPageFrame({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle?: string;
  children: ReactNode;
}) {
  return (
    <main id="main" className="mx-auto flex w-full max-w-hc-content flex-col gap-hc-lg p-hc-md md:p-hc-xl">
      <HcPageHeader title={title} subtitle={subtitle} />
      {children}
    </main>
  );
}

export function CaregiverPanel({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="flex flex-col gap-hc-md rounded-hc-sm border border-hc-border bg-hc-surface p-hc-md shadow-hc-card">
      <h2 className="m-0 text-hc-subtitle text-hc-text-primary">{title}</h2>
      {children}
    </section>
  );
}
