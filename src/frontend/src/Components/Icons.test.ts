import { BookOpen, Circle, House } from 'lucide-react';
import { describe, expect, it } from 'vitest';
import { menuIcon } from './Icons';

describe('menuIcon', () => {
    it('maps menu keys to icons', () => {
        expect(menuIcon('home')).toBe(House);
        expect(menuIcon('study')).toBe(BookOpen);
    });

    it.each(['', 'bi-house', 'constructor', 'toString'])('falls back to a circle for %j', (key) => {
        expect(menuIcon(key)).toBe(Circle);
    });
});
