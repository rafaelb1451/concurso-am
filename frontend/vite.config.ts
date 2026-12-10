import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv, type Plugin } from 'vite'

/**
 * Verificação do site no AdSense (meta tag na home). Sem VITE_ADSENSE_PUBLISHER_ID, nada é inserido.
 * É só a identificação: o app não carrega script de anúncio.
 */
function verificacaoAdsense(publisher = ''): Plugin {
  return {
    name: 'verificacao-adsense',
    transformIndexHtml: () =>
      /^ca-pub-\d{16}$/.test(publisher)
        ? [{ tag: 'meta', attrs: { name: 'google-adsense-account', content: publisher }, injectTo: 'head' }]
        : [],
  }
}

export default defineConfig(({ mode }) => ({
  plugins: [react(), tailwindcss(), verificacaoAdsense(loadEnv(mode, '.').VITE_ADSENSE_PUBLISHER_ID)],
  server: {
    port: 5173,
    proxy: {
      // páginas que o backend monta em HTML (SeoController)
      '^/(editais|materiais|materias|faq|sobre|contato)(/|$)': 'http://localhost:8080',
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
}))
