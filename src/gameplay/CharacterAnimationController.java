import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;

/** Loads, selects, and grounds idle, walk, interact, and celebrate character frames. */
final class CharacterAnimationController {
    private CharacterAnimationController() {}

    /**
     * Character PNGs contain a few transparent rows below the shoes.  Rendering the
     * complete 64x64 canvas directly against a platform therefore leaves the visible
     * feet above the floor.  Cache the transparent bottom inset per image so every
     * frame can be anchored by its visible pixels instead of its file bounds.
     */
    private static final Map<Image, Integer> BOTTOM_TRANSPARENT_ROWS = new IdentityHashMap<>();

    static void load(GamePanel panel) {
        panel.idleFramesRight = loadFrames("Character/idle/kanan", 4);
        panel.idleFramesLeft = loadFrames("Character/idle/kiri", 4);
        panel.walkFramesRight = loadFrames("Character/walk/kanan", 6);
        panel.walkFramesLeft = loadFrames("Character/walk/kiri", 6);
        panel.interactFramesRight = loadFrames("Character/interact/kanan", 4);
        panel.interactFramesLeft = loadFrames("Character/interact/kiri", 4);
        panel.celebrateFramesRight = loadFrames("Character/celebrate/kanan", 6);
        panel.celebrateFramesLeft = loadFrames("Character/celebrate/kiri", 6);

        panel.characterFramesLoaded = hasAny(panel.idleFramesRight)
                && hasAny(panel.idleFramesLeft)
                && hasAny(panel.walkFramesRight)
                && hasAny(panel.walkFramesLeft);
        panel.walkFramesLoaded = panel.characterFramesLoaded;
        System.out.println("[Character] Core animation assets loaded: " + panel.characterFramesLoaded);
    }

    static void update(GamePanel panel, boolean moving) {
        int frameCount = frameCount(panel, moving);
        int speed = moving ? panel.ANIM_SPEED : Math.max(8, panel.ANIM_SPEED + 2);
        panel.animTimer++;
        if (panel.animTimer >= speed) {
            panel.animTimer = 0;
            panel.animFrame = (panel.animFrame + 1) % Math.max(1, frameCount);
        }

        if (panel.interactionAnimTicks > 0) panel.interactionAnimTicks--;
        if (panel.celebrateAnimTicks > 0) panel.celebrateAnimTicks--;
    }

    static Image currentFrame(GamePanel panel, boolean moving) {
        Image[] frames;
        if (panel.celebrateAnimTicks > 0) {
            frames = panel.facingRight ? panel.celebrateFramesRight : panel.celebrateFramesLeft;
        } else if (panel.interactionAnimTicks > 0) {
            frames = panel.facingRight ? panel.interactFramesRight : panel.interactFramesLeft;
        } else if (moving) {
            frames = panel.facingRight ? panel.walkFramesRight : panel.walkFramesLeft;
        } else {
            frames = panel.facingRight ? panel.idleFramesRight : panel.idleFramesLeft;
        }
        return firstAvailable(frames, panel.animFrame);
    }

    /**
     * Returns the top-left Y coordinate that makes the visible shoe pixels touch the
     * supplied platform.  A tiny perspective-dependent sink prevents a one-pixel halo
     * between the shoes and the deck after nearest-neighbour scaling.
     */
    static int groundedTopY(GamePanel panel, Image frame, int platformY, int targetHeight) {
        int scaledTransparentBottom = scaledTransparentBottom(frame, targetHeight);
        double sinkRatio = "laut".equals(panel.selectedMap) ? 0.018 : 0.004;
        int contactSink = Math.max(1, (int) Math.round(targetHeight * sinkRatio));
        return platformY - targetHeight + scaledTransparentBottom + contactSink;
    }

    static int scaledTransparentBottom(Image frame, int targetHeight) {
        if (frame == null || targetHeight <= 0) return 0;
        int sourceHeight = frame.getHeight(null);
        if (sourceHeight <= 0) return 0;
        int transparentRows = bottomTransparentRows(frame);
        return (int) Math.round(transparentRows * targetHeight / (double) sourceHeight);
    }

    private static int frameCount(GamePanel panel, boolean moving) {
        if (panel.celebrateAnimTicks > 0) return 6;
        if (panel.interactionAnimTicks > 0) return 4;
        return moving ? 6 : 4;
    }

    private static Image[] loadFrames(String directory, int count) {
        Image[] frames = new Image[count];
        for (int index = 0; index < count; index++) {
            String fileName = String.format("frame_%03d.png", index);
            frames[index] = AssetLoader.loadImage(directory + "/" + fileName);
        }
        return frames;
    }

    private static boolean hasAny(Image[] frames) {
        if (frames == null) return false;
        for (Image frame : frames) if (frame != null) return true;
        return false;
    }

    private static Image firstAvailable(Image[] frames, int preferredIndex) {
        if (frames == null || frames.length == 0) return null;
        int start = Math.floorMod(preferredIndex, frames.length);
        for (int offset = 0; offset < frames.length; offset++) {
            Image frame = frames[(start + offset) % frames.length];
            if (frame != null) return frame;
        }
        return null;
    }

    private static int bottomTransparentRows(Image frame) {
        Integer cached = BOTTOM_TRANSPARENT_ROWS.get(frame);
        if (cached != null) return cached;

        int rows = 0;
        if (frame instanceof BufferedImage bufferedImage) {
            outer:
            for (int y = bufferedImage.getHeight() - 1; y >= 0; y--) {
                for (int x = 0; x < bufferedImage.getWidth(); x++) {
                    int alpha = (bufferedImage.getRGB(x, y) >>> 24) & 0xFF;
                    if (alpha > 8) break outer;
                }
                rows++;
            }
        }
        BOTTOM_TRANSPARENT_ROWS.put(frame, rows);
        return rows;
    }
}
