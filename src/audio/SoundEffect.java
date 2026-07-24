/** Original one-shot effects bundled with Arcane Angler. */
enum SoundEffect {
    UI_MOVE("/audio/sfx/ui_move.wav", -13.0f, 35),
    UI_CONFIRM("/audio/sfx/ui_confirm.wav", -9.0f, 80),
    UI_BACK("/audio/sfx/ui_back.wav", -10.0f, 80),
    PAGE_OPEN("/audio/sfx/page_open.wav", -12.0f, 140),
    PAUSE("/audio/sfx/pause.wav", -11.0f, 140),

    FOOTSTEP_WOOD("/audio/sfx/footstep_wood.wav", -13.0f, 125),
    CAST_SWISH("/audio/sfx/cast_swish.wav", -7.0f, 250),
    BOBBER_SPLASH("/audio/sfx/bobber_splash.wav", -7.0f, 250),
    FISH_BITE("/audio/sfx/fish_bite.wav", -4.0f, 350),
    HOOK_SET("/audio/sfx/hook_set.wav", -7.0f, 180),
    REEL_TICK("/audio/sfx/reel_tick.wav", -13.0f, 85),
    LINE_TENSION("/audio/sfx/line_tension.wav", -14.0f, 260),
    FISH_STRUGGLE("/audio/sfx/fish_struggle.wav", -12.0f, 360),
    CATCH_SUCCESS("/audio/sfx/catch_success.wav", -5.0f, 900),
    CATCH_FAIL("/audio/sfx/catch_fail.wav", -8.0f, 700),

    SHOP_OPEN("/audio/sfx/shop_open.wav", -8.0f, 300),
    SHOP_CLOSE("/audio/sfx/shop_close.wav", -10.0f, 220),
    SELL_FISH("/audio/sfx/sell_fish.wav", -5.0f, 180),
    BUY_UPGRADE("/audio/sfx/buy_upgrade.wav", -6.0f, 400),
    AREA_TRAVEL("/audio/sfx/area_travel.wav", -8.0f, 700),
    QTE_CORRECT("/audio/sfx/qte_correct.wav", -11.0f, 60),
    QTE_WRONG("/audio/sfx/qte_wrong.wav", -7.0f, 250);

    final String resourcePath;
    final float gainDb;
    final long cooldownMillis;

    SoundEffect(String resourcePath, float gainDb, long cooldownMillis) {
        this.resourcePath = resourcePath;
        this.gainDb = gainDb;
        this.cooldownMillis = cooldownMillis;
    }
}
