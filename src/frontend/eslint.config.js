import js from '@eslint/js';
import reactHooks from 'eslint-plugin-react-hooks';
import reactRefresh from 'eslint-plugin-react-refresh';
import { defineConfig, globalIgnores } from 'eslint/config';
import globals from 'globals';
import tseslint from 'typescript-eslint';

export default defineConfig([
    globalIgnores(['dist']),
    {
        files: ['**/*.{ts,tsx}'],
        extends: [
            js.configs.recommended,
            tseslint.configs.recommended,
            reactHooks.configs.flat.recommended,
            reactRefresh.configs.vite,
        ],
        languageOptions: {
            ecmaVersion: 'latest',
            globals: globals.browser,
        },
    },
    {
        // Framework-free modules must stay reusable by a future React Native app.
        files: ['src/{Api,Auth,I18n,Poker,Storage,Theme}/**/*.ts'],
        rules: {
            'no-restricted-imports': [
                'error',
                {
                    patterns: [
                        {
                            regex: '^(react|react-dom|react-router)(/.*)?$',
                            message: 'Framework-free modules must not depend on React or the router.',
                        },
                        { regex: '\\.css$', message: 'Framework-free modules must not import styles.' },
                        {
                            regex: '^@/(Components|Hooks|Layouts|Pages)(/.*)?$',
                            message: 'Framework-free modules must not import UI code.',
                        },
                    ],
                },
            ],
            'no-restricted-globals': ['error', 'window', 'document', 'localStorage', 'navigator', 'matchMedia'],
        },
    },
    {
        files: ['src/**/*.test.{ts,tsx}', 'src/Test/**/*.{ts,tsx}'],
        rules: {
            'react-refresh/only-export-components': 'off',
        },
    },
]);
