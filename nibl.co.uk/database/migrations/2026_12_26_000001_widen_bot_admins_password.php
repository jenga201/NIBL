<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    /**
     * Make room for salted hashes: niblirc stores PBKDF2 values, which do not
     * fit in the 32 characters of the old MD5 column. Existing rows keep their
     * value; the bot replaces it when the admin chooses a new password.
     */
    public function up(): void
    {
        Schema::table('bot_admins', function (Blueprint $table) {
            $table->string('password', 255)->change();
        });
    }

    public function down(): void
    {
        // Forward-only: a 32-character column would cut off the new hashes.
    }
};
