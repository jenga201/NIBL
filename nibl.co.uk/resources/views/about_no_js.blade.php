@extends('layouts.app_no_js')

@section('title', 'About us')

@section('header', 'About us')

@section('content')
    <h2 class="font-bold text-2xl">Staff</h2>
    <article class="grid lg:grid-cols-4 md:grid-cols-3 sm:grid-cols-2 gap-4 mt-4">
        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">Sirus</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Founder of #nibl.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">Jenga</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Co-Founder of #nibl. Writes the databits.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">dark_hero_magus</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Admin, request filler, takes "all you can eat" as a personal challenge.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">Anonymous</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Admin, Tech Guru, Maple syrup connoisseur.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">Rand</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Admin, creator of NIBL IRC Plugin/Addons.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">_Maru_</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Ooinuza framework creator.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">Upa|Kun</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Ooinuza plugin coder.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">[M]-V</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Some people call him the Arutha Master.</div>
        </div>

        <div class="border border-gray-300 rounded-sm p-4 bg-white dark:bg-gray-800 dark:border-gray-800">
            <div class="text-lg font-bold w-full">kamo</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">Website creator.</div>
        </div>
    </article>

    <h2 class="font-bold mt-4 text-2xl">Code</h2>
    <p>Our code is hosted at <a class="underline" href="https://github.com/jenga201">github.com/jenga201</a>. Most popular packages are linked below:</p>
    <article class="grid lg:grid-cols-4 md:grid-cols-3 sm:grid-cols-2 gap-4 mt-4">
        <a href="https://github.com/jenga201/NIBL" target="_blank" rel="noopener" class="border border-gray-300 rounded-sm p-4 bg-white hover:bg-gray-100 dark:bg-gray-800 dark:border-gray-800 dark:hover:bg-gray-900">
            <div class="text-lg font-medium w-full">NIBL Stack</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">#nibl@irc.rizon.com</div>
        </a>

        <a href="https://github.com/NIBLCO/niblscripts" target="_blank" rel="noopener" class="border border-gray-300 rounded-sm p-4 bg-white hover:bg-gray-100 dark:bg-gray-800 dark:border-gray-800 dark:hover:bg-gray-900">
            <div class="text-lg font-medium w-full">NIBL Scripts</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">mIRC and HexChat IRC Scripts to use on #NIBL.</div>
        </a>

        <a href="https://github.com/jenga201/iroffer-dinoex" target="_blank" rel="noopener" class="border border-gray-300 rounded-sm p-4 bg-white hover:bg-gray-100 dark:bg-gray-800 dark:border-gray-800 dark:hover:bg-gray-900">
            <div class="text-lg font-medium w-full">iroffer</div>
            <div class="font-medium text-gray-600 dark:text-gray-300">iroffer-dinoex config and autoinstall script.</div>
        </a>
    </article>

@endsection
