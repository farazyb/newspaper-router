import playwright from 'eslint-plugin-playwright';
import baseConfig from '../eslint.config.mjs';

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
  },
  {
    files: ['**/*.ts'],
    plugins: { playwright },
    rules: {
      'playwright/prefer-web-first-assertions': 'error',
      'no-restricted-syntax': [
        'error',
        {
          selector: [
            "CallExpression[callee.name='expect'] > CallExpression[callee.property.name=/^(url|title)$/]",
            "CallExpression[callee.name='expect'] > AwaitExpression > CallExpression[callee.property.name=/^(url|title)$/]",
          ].join(', '),
          message:
            'Use auto-waiting toHaveURL() or toHaveTitle() on the page instead.',
        },
      ],
    },
  },
];
