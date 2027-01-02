<?php

namespace Tests\Support;

/**
 * The part of Meilisearch that paging depends on: filters, and the order of the
 * hits. With a query, exact matches come before typo matches, and `sort` only
 * orders the hits within those two groups (the default ranking rules).
 */
final class FakeMeilisearch
{
    /** @param list<array<string, mixed>> $docs */
    public function __construct(private readonly array $docs) {}

    /**
     * @param  array<string, mixed>  $params
     * @return array<string, mixed>
     */
    public function search(?string $query, array $params): array
    {
        $hits = array_values(array_filter(
            $this->docs,
            fn (array $doc): bool => $this->rank($doc, $query) !== null && $this->passes($doc, (array) ($params['filter'] ?? []))
        ));

        usort($hits, function (array $a, array $b) use ($query, $params): int {
            $order = $this->rank($a, $query) <=> $this->rank($b, $query);

            foreach ($params['sort'] ?? [] as $rule) {
                [$key, $direction] = explode(':', $rule);
                $order = $order ?: ($direction === 'asc' ? 1 : -1) * ($a[$key] <=> $b[$key]);
            }

            return $order;
        });

        $offset = $params['offset'] ?? 0;
        $limit = $params['limit'] ?? 20;

        return [
            'hits' => array_slice($hits, $offset, $limit),
            'offset' => $offset,
            'limit' => $limit,
            'estimatedTotalHits' => count($hits),
            'processingTimeMs' => 0,
            'query' => (string) $query,
        ];
    }

    /** 0: exact match, 1: match with a typo, null: no match. */
    private function rank(array $doc, ?string $query): ?int
    {
        if ($query === null) {
            return 0;
        }

        $words = preg_split('/\W+/', strtolower($doc['name']), -1, PREG_SPLIT_NO_EMPTY);
        if (in_array($query, $words, true)) {
            return 0;
        }

        foreach ($words as $word) {
            if (levenshtein($word, $query) <= 2) {
                return 1;
            }
        }

        return null;
    }

    /** @param list<string> $filters */
    private function passes(array $doc, array $filters): bool
    {
        foreach ($filters as $filter) {
            $any = false;
            foreach (explode(' OR ', $filter) as $group) {
                $all = true;
                foreach (explode(' AND ', trim($group, '()')) as $condition) {
                    $all = $all && $this->compare($doc, $condition);
                }
                $any = $any || $all;
            }
            if (! $any) {
                return false;
            }
        }

        return true;
    }

    private function compare(array $doc, string $condition): bool
    {
        [$key, $operator, $raw] = explode(' ', $condition, 3);
        $value = $raw === 'true' ? true : (str_starts_with($raw, '"') ? stripslashes(substr($raw, 1, -1)) : (int) $raw);

        return match ($operator) {
            '=' => $doc[$key] === $value,
            '<' => $doc[$key] < $value,
            '>' => $doc[$key] > $value,
        };
    }
}
