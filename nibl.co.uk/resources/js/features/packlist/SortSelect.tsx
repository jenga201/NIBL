import type { ChangeEvent } from 'react';
import { isSortKey, type SortKey, type SortState } from './types';

type Props = {
    value: SortState;
    showBot: boolean;
    onChange: (sort: SortState) => void;
};

const OPTIONS: { key: SortKey; ascending: string; descending: string }[] = [
    { key: 'number', descending: 'Pack, high to low', ascending: 'Pack, low to high' },
    { key: 'name', ascending: 'Filename, A to Z', descending: 'Filename, Z to A' },
    { key: 'sizekbits', descending: 'Size, large to small', ascending: 'Size, small to large' },
    { key: 'bot_name', ascending: 'Bot, A to Z', descending: 'Bot, Z to A' },
];

// The card layout has no column headers to click, so it sorts with this menu.
export function SortSelect({ value, showBot, onChange }: Props) {
    const options = OPTIONS.filter((option) => showBot || option.key !== 'bot_name');

    const handleChange = (event: ChangeEvent<HTMLSelectElement>) => {
        const [key, direction] = event.target.value.split(':');
        if (isSortKey(key)) {
            onChange({ key, direction: direction === 'asc' ? 'asc' : 'desc' });
        }
    };

    return (
        <label className="inline-flex items-center gap-2 text-sm lg:hidden">
            <span>Sort</span>
            <select
                value={`${value.key}:${value.direction}`}
                onChange={handleChange}
                className="min-h-11 py-1 px-2 border bg-white dark:bg-gray-900 dark:border-gray-700"
            >
                {options.flatMap((option) => [
                    <option key={`${option.key}:desc`} value={`${option.key}:desc`}>
                        {option.descending}
                    </option>,
                    <option key={`${option.key}:asc`} value={`${option.key}:asc`}>
                        {option.ascending}
                    </option>,
                ])}
            </select>
        </label>
    );
}
