/**
 * Persistent text storage. Async so a React Native implementation (AsyncStorage) or a backend can replace the
 * browser one behind the same interface.
 */
export interface KeyValueStorage {
    get(key: string): Promise<string | null>;
    set(key: string, value: string): Promise<void>;
    remove(key: string): Promise<void>;
}

/** Storage on top of the Web Storage API (`localStorage`), passed in so this module stays platform-free. */
export class WebStorageAdapter implements KeyValueStorage {
    private readonly storage: Storage;

    constructor(storage: Storage) {
        this.storage = storage;
    }

    async get(key: string): Promise<string | null> {
        return this.storage.getItem(key);
    }

    async set(key: string, value: string): Promise<void> {
        this.storage.setItem(key, value);
    }

    async remove(key: string): Promise<void> {
        this.storage.removeItem(key);
    }
}

/** Storage kept in memory, for tests. */
export class MemoryStorage implements KeyValueStorage {
    readonly values = new Map<string, string>();

    async get(key: string): Promise<string | null> {
        return this.values.get(key) ?? null;
    }

    async set(key: string, value: string): Promise<void> {
        this.values.set(key, value);
    }

    async remove(key: string): Promise<void> {
        this.values.delete(key);
    }
}
