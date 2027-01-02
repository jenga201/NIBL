<?php

namespace Tests\Feature;

use App\Models\Bot;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Meilisearch\Client;
use Meilisearch\Endpoints\Indexes;
use Meilisearch\Search\SearchResult;
use Mockery;
use PHPUnit\Framework\Attributes\DataProvider;
use Tests\Support\FakeMeilisearch;
use Tests\Support\XdccData;
use Tests\TestCase;

/**
 * Walks the pack lists with the cursors of the API: no pack twice, none left
 * out, the same total on every page, and Prev gives the page before.
 */
class PackPagingTest extends TestCase
{
    use RefreshDatabase;
    use XdccData;

    private const SIZE = 4;

    private Bot $bot;

    protected function setUp(): void
    {
        parent::setUp();

        $this->bot = $this->createBot('Test|Bot');
    }

    /** @return array<string, array{string, int}> path and the number of packs */
    public static function meilisearchLists(): array
    {
        return [
            'search, best matches have low numbers' => ['/api/search/page?query=keroro&', 18],
            'search in one bot' => ['/api/search/{bot}/page?query=keroro&', 18],
            'bot list' => ['/api/packs/{bot}/page?', 23],
        ];
    }

    #[DataProvider('meilisearchLists')]
    public function test_meilisearch_pages(string $path, int $total): void
    {
        $this->useMeilisearch();

        foreach (['number', 'name', 'sizekbits'] as $sort) {
            foreach (['asc', 'desc'] as $direction) {
                $this->assertPagesFit("{$path}sort={$sort}&direction={$direction}", $total);
            }
        }
    }

    public function test_exact_matches_stay_on_top_of_a_search(): void
    {
        $this->useMeilisearch();

        $names = array_column($this->page('/api/search/page?query=keroro&sort=number&direction=desc')['data'], 'name');

        $this->assertSame(['Keroro - 03', 'Keroro - 02', 'Keroro - 01', 'Kuroro - 15'], $names);
    }

    public function test_a_search_cursor_from_before_an_update_starts_at_page_one(): void
    {
        $this->useMeilisearch();
        $path = '/api/search/page?query=keroro&sort=number&direction=desc';
        $old = base64_encode('{"k":"number","d":"desc","o":"after","v":7,"i":7}');

        $this->assertSame($this->page($path), $this->page($path, rtrim($old, '=')));
    }

    public function test_database_pages(): void
    {
        for ($number = 1; $number <= 18; $number++) {
            $this->createPack($this->bot, $number, sprintf('Keroro - %02d', $number), sizekbits: intdiv($number, 3));
        }

        foreach (['/api/search/page?query=keroro&fuzzy=0&', '/api/packs/{bot}/page?'] as $path) {
            foreach (['number', 'name', 'sizekbits'] as $sort) {
                foreach (['asc', 'desc'] as $direction) {
                    $this->assertPagesFit("{$path}sort={$sort}&direction={$direction}", 18);
                }
            }
        }
    }

    private function assertPagesFit(string $path, int $total): void
    {
        $pages = [$this->page($path)];
        while (($next = end($pages)['meta']['next']) !== null && count($pages) < 20) {
            $pages[] = $this->page($path, $next);
        }

        $ids = array_merge(...array_map($this->ids(...), $pages));
        $this->assertCount($total, $ids, "{$path}: number of packs on all pages");
        $this->assertCount($total, array_unique($ids), "{$path}: a pack is there twice");
        $this->assertSame([$total], array_values(array_unique(array_map(fn ($page) => $page['meta']['total'], $pages))), "{$path}: total");

        $this->assertNull($pages[0]['meta']['prev']);
        $page = end($pages);
        for ($i = count($pages) - 2; $i >= 0; $i--) {
            $page = $this->page($path, $page['meta']['prev']);
            $this->assertSame($this->ids($pages[$i]), $this->ids($page), "{$path}: Prev to page ".($i + 1));
            $this->assertSame($total, $page['meta']['total'], "{$path}: total after Prev");
        }
        $this->assertNull($page['meta']['prev']);

        $last = $this->page($path, 'last');
        $this->assertSame(end($ids), $this->ids($last)[count($last['data']) - 1], "{$path}: Last");
        $this->assertNull($last['meta']['next']);
        $this->assertSame($total, $last['meta']['total']);
    }

    /** @return array{data: list<array<string, mixed>>, meta: array<string, mixed>} */
    private function page(string $path, ?string $cursor = null): array
    {
        $url = str_replace('{bot}', (string) $this->bot->id, $path).'&size='.self::SIZE;

        return $this->getJson($cursor === null ? $url : "{$url}&cursor={$cursor}")->assertOk()->json();
    }

    /** @return list<int> */
    private function ids(array $page): array
    {
        return array_column($page['data'], 'id');
    }

    /** 3 exact matches with low numbers, 15 typo matches above them, 5 other packs. */
    private function useMeilisearch(): void
    {
        $names = [];
        for ($i = 1; $i <= 23; $i++) {
            $names[$i] = match (true) {
                $i <= 3 => sprintf('Keroro - %02d', $i),
                $i <= 18 => sprintf('Kuroro - %02d', $i - 3),
                default => sprintf('Another Show - %02d', $i),
            };
        }

        $docs = [];
        foreach ($names as $number => $name) {
            $docs[] = [
                'id' => $number,
                'bot_id' => (int) $this->bot->id,
                'bot_name' => 'Test|Bot',
                'bot_active' => true,
                'bot_batch_enabled' => true,
                'number' => $number,
                'name' => $name,
                'size' => '1.0G',
                'sizekbits' => intdiv($number, 3),
                'episode_number' => 1,
                'last_modified' => '2026-01-01T00:00:00.000000Z',
            ];
        }

        // A bot is listed only when it has packs in the database.
        $this->createPack($this->bot, 1, $names[1]);

        $fake = new FakeMeilisearch($docs);
        $index = Mockery::mock(Indexes::class);
        $index->shouldReceive('search')->andReturnUsing(
            fn (?string $query, array $params = []) => new SearchResult($fake->search($query, $params))
        );
        $client = Mockery::mock(Client::class);
        $client->shouldReceive('index')->andReturn($index);

        config(['meili.enabled' => true]);
        $this->app->instance(Client::class, $client);
    }
}
