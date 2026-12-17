module.exports = {
  technical: [
    'index',
    {
      type: 'category',
      label: 'Solución',
      collapsed: false,
      items: ['functional-requirements', 'architecture', 'technical-design', 'database-design', 'security-design'],
    },
    {
      type: 'category',
      label: 'Cómo usarla',
      collapsed: false,
      items: ['deployment-guide', 'api-contracts'],
    },
    {
      type: 'category',
      label: 'Calidad y pruebas',
      collapsed: false,
      items: ['quality-gates', 'test-matrix', 'performance-testing', 'requirements-traceability'],
    },
    {
      type: 'category',
      label: 'Decisiones técnicas',
      items: ['adr/0001-design-decisions', 'adr/0002-docker-documentation', 'interview-guide'],
    },
  ],
};
