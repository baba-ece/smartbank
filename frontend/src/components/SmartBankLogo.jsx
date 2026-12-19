import React from 'react';

export default function SmartBankLogo({ light = false, size = 'md' }) {
  const iconSize = size === 'sm' ? 'h-8 w-8' : size === 'lg' ? 'h-11 w-11' : 'h-9 w-9';
  const textClass = light ? 'text-white' : 'text-bank-navy dark:text-white';

  return (
    <div className="inline-flex items-center gap-2.5 select-none">
      <div className={`${iconSize} rounded-xl bg-gradient-to-br from-bank-blue via-bank-royal to-blue-500 p-1.5 shadow-md ring-1 ring-amber-400/50 flex items-center justify-center`}>
        <svg viewBox="0 0 24 24" fill="none" className="h-full w-full">
          <path
            d="M12 2L4 5.5V11.5C4 16.5 7.4 21 12 22.5C16.6 21 20 16.5 20 11.5V5.5L12 2Z"
            stroke="#FBBF24"
            strokeWidth="1.8"
            fill="rgba(255,255,255,0.08)"
          />
          <path
            d="M9 12.5L11 14.5L15.5 9.5"
            stroke="#FFFFFF"
            strokeWidth="2.1"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      </div>
      <div className="leading-tight">
        <span className={`text-lg font-extrabold tracking-tight ${textClass}`}>
          Smart<span className="text-amber-500">Bank</span>
        </span>
        <span className={`block text-[10px] font-semibold uppercase tracking-widest ${light ? 'text-blue-200' : 'text-slate-400'}`}>
          Digital Banking
        </span>
      </div>
    </div>
  );
}
