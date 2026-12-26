<div>
    <div class="flex flex-wrap items-center justify-between gap-2 sticky top-0 bg-gray-100 dark:bg-gray-700 pt-2 pb-1 z-10">
        <h2 class="font-bold text-2xl">Latest releases</h2>
        <div class="flex flex-wrap gap-2">
            <button id="enable-copy-as-batch" class="max-lg:min-h-11 py-1 px-2 bg-gray-800 hover:bg-gray-700 text-gray-100 dark:bg-gray-900 dark:hover:bg-gray-800">Enable batch mode</button>
            <button id="disable-copy-as-batch" class="hidden max-lg:min-h-11 py-1 px-2 border border-gray-800 hover:bg-gray-700 text-gray-700 hover:text-gray-100 dark:text-gray-300 dark:hover:text-gray-200">Disable batch mode</button>
            <button id="clear-selected-batch" class="hidden max-lg:min-h-11 py-1 px-2 border border-gray-800 hover:bg-gray-700 text-gray-700 hover:text-gray-100 dark:text-gray-300 dark:hover:text-gray-200">Clear selected</button>
            <button id="copy-as-batch" class="hidden max-lg:min-h-11 py-1 px-2 bg-gray-800 hover:bg-gray-700 text-gray-100 dark:bg-gray-900 dark:hover:bg-gray-800">Copy selected</button>
        </div>
    </div>

    <div class="my-4 bg-white p-0 dark:bg-gray-800">
        <table class="pack-table border-collapse table-fixed w-full bg-white relative shadow-sm dark:bg-gray-800">
            <colgroup>
                <col style="width: 200px" />
                <col style="width: 80px" />
                <col style="width: 100px" />
                <col />
                <col style="width: 180px" />
            </colgroup>
            <thead>
            <tr class="text-left">
                <th class="py-2 px-3 border-b border-gray-800 bg-gray-800 text-gray-200 rounded-tl dark:bg-gray-900">Bot</th>
                <th class="py-2 px-3 border-b border-gray-800 bg-gray-800 text-gray-200 dark:bg-gray-900">Pack</th>
                <th class="py-2 px-3 border-b border-gray-800 bg-gray-800 text-gray-200 dark:bg-gray-900">Size</th>
                <th class="py-2 px-3 border-b border-gray-800 bg-gray-800 text-gray-200 dark:bg-gray-900">Filename</th>
                <th class="py-2 px-3 border-b border-gray-800 bg-gray-800 text-gray-200 rounded-tr dark:bg-gray-900 text-center">Actions</th>
            </tr>
            </thead>
            <tbody>
            @foreach ($latest as $pack)
            <tr class="text-left hover:bg-gray-100 dark:hover:bg-gray-700">
                <td class="pack-bot border-dashed border-t border-gray-200 px-3 py-2 dark:border-gray-700">
                    <a href="/bots/{{ $pack->getBot()->getName() }}" class="block truncate hover:underline" title="{{ $pack->getBot() }}">{{ $pack->getBot() }}</a>
                </td>
                <td class="pack-number border-dashed border-t border-gray-200 px-3 py-2 dark:border-gray-700">{{ $pack->getNumber() }}</td>
                <td class="pack-size border-dashed border-t border-gray-200 px-3 py-2 dark:border-gray-700">{{ $pack->getSizeReadable() }}</td>
                <td class="pack-name border-dashed border-t border-gray-200 px-3 py-2 dark:border-gray-700">
                    <span class="block wrap-anywhere">{{ $pack->getName() }}</span>
                </td>
                <td class="pack-actions border-dashed border-t border-gray-200 px-3 py-2 dark:border-gray-700">
                    <div class="flex items-center justify-center gap-2">
                        <button class="copy-data w-20 max-lg:min-h-11 py-1 px-2 bg-gray-300 hover:bg-gray-200 dark:bg-gray-900 dark:hover:bg-gray-800" data-botpack="{{ $pack->getNumber() }}" data-botname="{{ $pack->getBot() }}">Copy</button>
                        @if ($pack->getBot()->isBatchEnabled())
                        <label class="batch-copy-checkbox hidden items-center space-x-2">
                            <input type="checkbox"
                                   name="batch"
                                   value="1"
                                   data-botpack="{{ $pack->getNumber() }}"
                                   data-botname="{{ $pack->getBot() }}"
                                   class="form-tick appearance-none h-6 w-6 border border-gray-300 rounded-md checked:bg-blue-600 checked:border-transparent dark:border-gray-600 dark:bg-gray-600">
                            <span class="text-gray-900 font-medium dark:text-gray-100">Batch</span>
                        </label>
                        @endif
                    </div>
                </td>
            </tr>
            @endforeach
            </tbody>
        </table>
    </div>
</div>