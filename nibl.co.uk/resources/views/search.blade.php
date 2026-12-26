@extends('layouts.app')

@section('title', 'Search')

@section('header', 'Search')

@section('scripts')
    @vite(['resources/js/packlist.tsx'])
@endsection

@section('content')
    <div data-pack-table></div>
@endsection