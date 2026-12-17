// El contenido del portal vive en docs/; no se mantiene una segunda copia.
module.exports = {
  title: 'Reto backend Pichincha',
  tagline: 'Conversión de moneda · Documentación técnica',
  url: 'http://localhost:3000',
  baseUrl: '/',
  trailingSlash: true,
  onBrokenLinks: 'throw',
  i18n: {
    defaultLocale: 'es',
    locales: ['es'],
  },
  markdown: { mermaid: true },
  themes: ['@docusaurus/theme-mermaid'],
  presets: [
    [
      'classic',
      {
        docs: {
          path: '../docs',
          routeBasePath: '/',
          numberPrefixParser: false,
          sidebarPath: require.resolve('./sidebars.js'),
        },
        blog: false,
        pages: false,
        theme: { customCss: require.resolve('./src/css/custom.css') },
      },
    ],
  ],
  themeConfig: {
    colorMode: {
      defaultMode: 'light',
      disableSwitch: true,
      respectPrefersColorScheme: false,
    },
    navbar: {
      title: 'Reto técnico',
      logo: { alt: 'Banco Pichincha', src: 'img/banco-pichincha.svg' },
      items: [
        { type: 'docSidebar', sidebarId: 'technical', position: 'left', label: 'Documentación' },
        { href: 'http://localhost:8081/swagger-ui.html', position: 'right', label: 'Swagger API' },
      ],
    },
    footer: {
      style: 'dark',
      links: [
        {
          title: 'Solución',
          items: [
            { label: 'Arquitectura', to: '/architecture/' },
            { label: 'Puesta en marcha', to: '/deployment-guide/' },
          ],
        },
        {
          title: 'Validación',
          items: [
            { label: 'Calidad y pruebas', to: '/quality-gates/' },
            { label: 'Trazabilidad', to: '/requirements-traceability/' },
          ],
        },
      ],
      copyright: 'Documentación de una solución para evaluación técnica. No es un portal oficial de Banco Pichincha.',
    },
    mermaid: {
      theme: { light: 'neutral', dark: 'neutral' },
    },
    prism: {
      additionalLanguages: ['java', 'sql', 'yaml'],
    },
  },
};
