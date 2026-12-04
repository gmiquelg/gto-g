import { describe, expect, it } from 'vitest';
import { MemoryStorage, WebStorageAdapter } from './KeyValueStorage';
import { PreferencesStore, preferencesKey, type Preferences } from './PreferencesStore';

const DEFAULTS: Preferences = { theme: 'dark', language: 'en' };

describe('PreferencesStore', () => {
    it('returns the defaults when nothing is saved', async () => {
        expect(await new PreferencesStore(new MemoryStorage()).load('device', DEFAULTS)).toEqual(DEFAULTS);
    });

    it('saves and loads per owner', async () => {
        const storage = new MemoryStorage();
        const store = new PreferencesStore(storage);
        await store.save('device', { theme: 'light', language: 'es' });

        expect(await store.load('device', DEFAULTS)).toEqual({ theme: 'light', language: 'es' });
        expect(await store.load('user-1', DEFAULTS)).toEqual(DEFAULTS);
        expect(storage.values.get(preferencesKey('device'))).toBe('{"theme":"light","language":"es"}');
    });

    it('replaces invalid saved values with the defaults', async () => {
        const storage = new MemoryStorage();
        const store = new PreferencesStore(storage);

        await storage.set(preferencesKey('device'), '{"theme":"blue","language":"es"}');
        expect(await store.load('device', DEFAULTS)).toEqual({ theme: 'dark', language: 'es' });

        await storage.set(preferencesKey('device'), 'not json');
        expect(await store.load('device', DEFAULTS)).toEqual(DEFAULTS);

        await storage.set(preferencesKey('device'), 'null');
        expect(await store.load('device', DEFAULTS)).toEqual(DEFAULTS);
    });
});

describe('WebStorageAdapter', () => {
    it('reads, writes and removes values in a Web Storage', async () => {
        const adapter = new WebStorageAdapter(sessionStorage);
        expect(await adapter.get('key')).toBeNull();
        await adapter.set('key', 'value');
        expect(sessionStorage.getItem('key')).toBe('value');
        expect(await adapter.get('key')).toBe('value');
        await adapter.remove('key');
        expect(await adapter.get('key')).toBeNull();
    });
});
