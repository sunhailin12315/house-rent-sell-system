/** @type {import('tailwindcss').Config} */
// 设计令牌见 docs/portal-design.md §5.3（藏青主色版 v1.2）
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        navy: { DEFAULT: '#1D3557', dark: '#14263E', deep: '#12263F' },
        steel: { DEFAULT: '#3E6C9E', light: '#6FA3CC' },
        price: '#C2410C',
        page: '#F4F6F9',
        tint: '#E7EDF3',
        input: '#EDF1F5',
        line: '#DCE3EA',
        ink: { 1: '#1C2B3A', 2: '#5A6A7A', 3: '#93A0AE' }
      },
      boxShadow: {
        card: '0 4px 16px -4px rgba(0,0,0,0.10)',
        lift: '0 8px 24px -8px rgba(0,0,0,0.14)'
      },
      fontFamily: {
        sans: ['system-ui', '-apple-system', '"PingFang SC"', '"Microsoft YaHei"', 'sans-serif']
      }
    }
  },
  plugins: []
}