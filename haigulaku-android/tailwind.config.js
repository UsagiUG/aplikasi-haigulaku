import daisyui from 'daisyui';
const base = { 'primary-content': '#ffffff', 'secondary-content': '#ffffff', 'info-content': '#ffffff', 'success-content': '#ffffff', 'error-content': '#ffffff', '--rounded-box': '1rem', '--rounded-btn': '0.75rem' };
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: { extend: {} },
  plugins: [daisyui],
  daisyui: {
    logs: false, darkTheme: 'dark',
    themes: [
      { haigulaku: { ...base, 'color-scheme': 'light', primary: '#2563eb', secondary: '#0e8fa3', accent: '#e8a400', 'accent-content': '#1a1200', neutral: '#13293d', 'neutral-content': '#e6eef5',
        'base-100': '#ffffff', 'base-200': '#f1f6f9', 'base-300': '#e1eaf0', 'base-content': '#13293d', info: '#6366f1', success: '#14a37f', warning: '#e8a400', 'warning-content': '#1a1200', error: '#e0485c' } },
      { dark: { ...base, 'color-scheme': 'dark', primary: '#5b93ff', 'primary-content': '#06142e', secondary: '#2dc4d6', 'secondary-content': '#04222a', accent: '#f5b942', 'accent-content': '#1a1200', neutral: '#223646', 'neutral-content': '#e6eef5',
        'base-100': '#152532', 'base-200': '#0e1a24', 'base-300': '#223646', 'base-content': '#e6eef5', info: '#8b93f6', 'info-content': '#0d1038', success: '#34d3a8', 'success-content': '#06281c', warning: '#f5b942', 'warning-content': '#1a1200', error: '#f87287', 'error-content': '#2a0a0a' } },
    ],
  },
};
