export declare const LOCALES: readonly string[];
export declare const DEFAULT_LOCALE: string;
export declare const LOCALE_STORAGE_KEY: string;
export declare function resolveDefaultLocale(stored: string | null | undefined): string;
export declare function isRtl(locale: string): boolean;
export declare function readStoredLocale(storage?: Pick<Storage, "getItem"> | undefined): string | null;
export declare function storeLocale(locale: string, storage?: Pick<Storage, "setItem"> | undefined): void;
