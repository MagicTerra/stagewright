package net.magicterra.stagewright.client;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;

/**
 * Whether this client draws the world. A client a scene run started does not, unless its scene asks with
 * {@code client.render}: drawing the world is most of a frame, and a client that finishes frames slowly runs fewer
 * ticks than a server ticking faster than real time. Screens and the HUD are still drawn, as input to a screen waits
 * for one. A client started any other way, a developer's or the lab's, is told nothing and draws.
 */
public final class WorldDrawing {

    /** The property the scene run sets on a game client; the engine's {@code SceneRun} names it too. */
    private static final String PROPERTY = "stagewright.client.render";

    private static final boolean SKIPPED = "false".equalsIgnoreCase(System.getProperty(PROPERTY));

    private WorldDrawing() {}

    /** True when this client does not draw the world. */
    public static boolean skipped() {
        return SKIPPED;
    }

    /**
     * Whether the player's section counts as shown, for the loading screen that waits on it. Drawn, it is the
     * renderer's answer; undrawn, no section is ever built, so the chunk having arrived is what counts, else every join
     * and dimension change would hold the screen up until its thirty-second timeout.
     */
    public static boolean sectionShown(LevelRenderer renderer, ClientLevel level, BlockPos pos) {
        // Not level.hasChunkAt: a client level answers true to it for every chunk, received or not.
        return SKIPPED
                ? level.getChunkSource()
                        .hasChunk(
                                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))
                : renderer.isSectionCompiled(pos);
    }

    /**
     * What the game reads back from drawing the world, done without drawing it: the crosshair's target, which attacking
     * and using act on; the camera, which sound is heard from and the entity drawn in the inventory screen measures
     * from; and the client's light updates, which only the level renderer runs.
     */
    public static void standIn(GameRenderer renderer, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(true);
        if (mc.getCameraEntity() == null) {
            mc.setCameraEntity(mc.player);
        }
        renderer.pick(partialTick);
        Entity viewer = mc.getCameraEntity() == null ? mc.player : mc.getCameraEntity();
        if (viewer != null) {
            CameraType view = mc.options.getCameraType();
            float cameraTick = level.tickRateManager().isEntityFrozen(viewer) ? 1.0f : partialTick;
            Camera camera = renderer.getMainCamera();
            camera.setup(level, viewer, !view.isFirstPerson(), view.isMirrored(), cameraTick);
            mc.getBlockEntityRenderDispatcher().prepare(level, camera, mc.hitResult);
            mc.getEntityRenderDispatcher().prepare(level, camera, mc.crosshairPickEntity);
        }
        level.pollLightUpdates();
        level.getChunkSource().getLightEngine().runLightUpdates();
    }
}
