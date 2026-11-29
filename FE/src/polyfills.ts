// sockjs-client expects the Node-style `global` alias when bundled by the dev server.
(globalThis as typeof globalThis & { global: typeof globalThis }).global = globalThis;
