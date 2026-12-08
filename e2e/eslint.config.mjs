import playwright from 'eslint-plugin-playwright';
import baseConfig from '../eslint.config.mjs';

// expect() on the URL or title of a page (or phone) reads it once; toHaveURL() and toHaveTitle() wait.
const PAGE_URL_OR_TITLE =
  'CallExpression[callee.object.name=/(page|phone)$/i][callee.property.name=/^(url|title)$/]';

export default [
  ...baseConfig,
  {
    files: ['**/*.ts'],
    languageOptions: {
      parserOptions: {
        projectService: true,
        tsconfigRootDir: import.meta.dirname,
      },
    },
    plugins: { playwright },
    rules: {
      'playwright/prefer-web-first-assertions': 'error',
      'no-restricted-syntax': [
        'error',
        {
          selector: [
            `CallExpression[callee.name='expect'] > ${PAGE_URL_OR_TITLE}`,
            `CallExpression[callee.name='expect'] > AwaitExpression > ${PAGE_URL_OR_TITLE}`,
          ].join(', '),
          message: 'Use auto-waiting toHaveURL() or toHaveTitle() instead.',
        },
      ],
    },
  },
];
