import { defineConfig } from 'vite';
import laravel from 'laravel-vite-plugin';
import tailwindcss from '@tailwindcss/vite';

// Oldest browsers the site must look right in. Tailwind 4 alone needs Chrome 111
// and Firefox 128; Lightning CSS adds the fallbacks (such as rgb for oklch colors).
const browsers = ['chrome100', 'edge100', 'firefox100', 'safari15.4', 'ios15.4'];

export default defineConfig({
    plugins: [
        laravel({
            input: ['resources/css/app.css', 'resources/js/app.js', 'resources/js/home.js', 'resources/js/packlist.tsx'],
            refresh: true,
        }),
        tailwindcss(),
    ],
    esbuild: {
        jsx: 'automatic',
    },
    build: {
        target: browsers,
        cssMinify: 'lightningcss',
    },
    server: {
        watch: {
            ignored: ['**/var/framework/views/**'],
        },
    },
});
