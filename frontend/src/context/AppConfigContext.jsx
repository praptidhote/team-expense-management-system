import React, { createContext, useContext, useState, useEffect } from 'react';
import api from '../services/api';
import { setDefaultCurrency } from '../utils/formatters';

const DEFAULT_CONFIG = {
  brandName: import.meta.env.VITE_BRAND_NAME || 'TeamExpense',
  tagline: 'Sign in to manage submissions, approvals, and budgets',
  defaultCurrency: import.meta.env.VITE_DEFAULT_CURRENCY || 'USD',
  supportedCurrencies: ['USD', 'INR', 'EUR', 'GBP'],
};

const AppConfigContext = createContext(DEFAULT_CONFIG);

export const AppConfigProvider = ({ children }) => {
  const [config, setConfig] = useState(DEFAULT_CONFIG);

  useEffect(() => {
    setDefaultCurrency(DEFAULT_CONFIG.defaultCurrency);
    const loadConfig = async () => {
      try {
        const res = await api.get('/auth/config');
        if (res?.data) {
          const merged = { ...DEFAULT_CONFIG, ...res.data };
          setDefaultCurrency(merged.defaultCurrency);
          setConfig(merged);
          if (merged.brandName) {
            document.title = `${merged.brandName} — Expense Approval & Management`;
          }
        }
      } catch {
        // Fallback silently to defaults when offline or unconfigured
      }
    };
    loadConfig();
  }, []);

  return (
    <AppConfigContext.Provider value={config}>
      {children}
    </AppConfigContext.Provider>
  );
};

export const useAppConfig = () => useContext(AppConfigContext);
