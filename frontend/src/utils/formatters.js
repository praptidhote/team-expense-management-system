let defaultCurrencyCode = import.meta.env.VITE_DEFAULT_CURRENCY || 'USD';

const CURRENCY_LOCALE_MAP = {
  INR: 'en-IN',
  USD: 'en-US',
  EUR: 'en-IE',
  GBP: 'en-GB',
};

const CURRENCY_SYMBOL_MAP = {
  INR: '₹',
  USD: '$',
  EUR: '€',
  GBP: '£',
};

export const setDefaultCurrency = (currency) => {
  if (currency && typeof currency === 'string') {
    defaultCurrencyCode = currency.trim().toUpperCase();
  }
};

export const getDefaultCurrency = () => defaultCurrencyCode;

export const getCurrencySymbol = (currency) => {
  const code = (currency || defaultCurrencyCode || 'USD').toUpperCase();
  return CURRENCY_SYMBOL_MAP[code] || `${code} `;
};

export const formatCurrency = (amount, currency) => {
  const code = (currency || defaultCurrencyCode || 'USD').toUpperCase();
  const locale = CURRENCY_LOCALE_MAP[code] || 'en-US';
  if (amount === undefined || amount === null || Number.isNaN(Number(amount))) {
    return `${getCurrencySymbol(code)}0.00`;
  }
  return new Intl.NumberFormat(locale, {
    style: 'currency',
    currency: code,
    minimumFractionDigits: 2,
  }).format(amount);
};

export const formatDate = (dateString) => {
  if (!dateString) return 'N/A';
  try {
    const date = new Date(dateString);
    return new Intl.DateTimeFormat('en-US', {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
    }).format(date);
  } catch {
    return dateString;
  }
};

export const formatDateTime = (dateTimeString) => {
  if (!dateTimeString) return 'N/A';
  try {
    const date = new Date(dateTimeString);
    return new Intl.DateTimeFormat('en-US', {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    }).format(date);
  } catch {
    return dateTimeString;
  }
};
