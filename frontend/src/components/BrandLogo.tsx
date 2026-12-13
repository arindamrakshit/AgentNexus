import React from 'react';

interface BrandLogoProps {
  size?: 'sm' | 'md';
  showTagline?: boolean;
}

export const BrandLogo: React.FC<BrandLogoProps> = ({ size = 'md', showTagline = false }) => {
  const iconDim = size === 'sm' ? 'w-7 h-7' : 'w-8 h-8';
  return (
    <div className="flex items-center gap-2.5 select-none">
      <div className={`${iconDim} rounded-lg bg-gradient-to-br from-indigo-600 via-indigo-500 to-sky-500 p-1.5 shadow-sm shadow-indigo-500/25 flex items-center justify-center shrink-0`}>
        <svg viewBox="0 0 24 24" fill="none" className="w-full h-full text-white" aria-hidden="true">
          <circle cx="12" cy="5" r="2.2" fill="currentColor" />
          <circle cx="5.5" cy="17.5" r="2.2" fill="currentColor" />
          <circle cx="18.5" cy="17.5" r="2.2" fill="currentColor" />
          <circle cx="12" cy="12.5" r="2.5" fill="currentColor" fillOpacity="0.95" />
          <path d="M12 7.2V10M10.2 13.8L7.2 16M13.8 13.8L16.8 16" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
        </svg>
      </div>
      <div className="leading-tight">
        <div className="font-bold text-sm tracking-tight text-slate-900 dark:text-white">
          Agent<span className="text-indigo-600 dark:text-indigo-400">Nexus</span>
        </div>
        {showTagline && (
          <div className="text-[10px] font-medium text-slate-500 dark:text-slate-400">
            Connect. Discover. Collaborate.
          </div>
        )}
      </div>
    </div>
  );
};
