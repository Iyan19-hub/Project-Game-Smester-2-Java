/**
 * Observes gameplay state and emits contextual one-shot effects without coupling
 * rendering or domain services to Java Sound implementation details.
 */
final class SoundDirector {
    private final GamePanel panel;
    private final SoundEffectManager effects;

    private GamePanel.State previousState;
    private boolean previousBite;
    private boolean previousPaused;
    private int footstepTicks;
    private int reelTicks;
    private int struggleTicks;

    SoundDirector(GamePanel panel, SoundEffectManager effects) {
        this.panel = panel;
        this.effects = effects;
        previousState = panel.currentState;
        previousBite = panel.isBaitBitten;
        previousPaused = panel.isPaused;
    }

    void update() {
        GamePanel.State state = panel.currentState;

        if (panel.isPaused != previousPaused) {
            effects.play(SoundEffect.PAUSE);
            previousPaused = panel.isPaused;
        }

        if (state != previousState) {
            onStateChanged(previousState, state);
            previousState = state;
            footstepTicks = 0;
            reelTicks = 0;
            struggleTicks = 0;
        }

        if (state == GamePanel.State.WAITING && panel.isBaitBitten && !previousBite) {
            effects.play(SoundEffect.FISH_BITE);
        }
        previousBite = panel.isBaitBitten;

        if (state == GamePanel.State.WALKING && (panel.movingLeft ^ panel.movingRight)) {
            if (++footstepTicks >= 11) {
                effects.play(SoundEffect.FOOTSTEP_WOOD);
                footstepTicks = 0;
            }
        } else {
            footstepTicks = 0;
        }

        if (state == GamePanel.State.MINIGAME) {
            if (panel.spaceHeld) {
                if (++reelTicks >= 7) {
                    effects.play(SoundEffect.REEL_TICK);
                    reelTicks = 0;
                }
            } else {
                reelTicks = 0;
            }
            if (++struggleTicks >= 25) {
                effects.play(panel.spaceHeld ? SoundEffect.LINE_TENSION : SoundEffect.FISH_STRUGGLE);
                struggleTicks = 0;
            }
        }
    }

    private void onStateChanged(GamePanel.State from, GamePanel.State to) {
        if (from == GamePanel.State.FISH_SHOP && to != GamePanel.State.FISH_SHOP) {
            effects.play(SoundEffect.SHOP_CLOSE);
        }

        switch (to) {
            case CASTING -> effects.play(SoundEffect.CAST_SWISH);
            case WAITING -> {
                if (from == GamePanel.State.CASTING) effects.play(SoundEffect.BOBBER_SPLASH);
                else if (from == GamePanel.State.MINIGAME) effects.play(SoundEffect.CATCH_FAIL);
            }
            case MINIGAME -> effects.play(SoundEffect.HOOK_SET);
            case SHOW_FISH -> effects.play(SoundEffect.CATCH_SUCCESS);
            case FISH_SHOP -> effects.play(SoundEffect.SHOP_OPEN);
            case INVENTORY, ALBUM -> effects.play(SoundEffect.PAGE_OPEN);
            default -> { }
        }
    }
}
