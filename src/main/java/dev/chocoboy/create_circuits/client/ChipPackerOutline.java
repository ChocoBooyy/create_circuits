package dev.chocoboy.create_circuits.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPackerItem;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPacking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class ChipPackerOutline {

    private static final double HEIGHT = 0.3;

    private ChipPackerOutline() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ChipPackerOutline::onRender);
    }

    private static void onRender(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || minecraft.player == null || minecraft.level == null) return;
        ItemStack packer = minecraft.player.getMainHandItem();
        if (!(packer.getItem() instanceof ChipPackerItem)) packer = minecraft.player.getOffhandItem();
        if (!(packer.getItem() instanceof ChipPackerItem)) return;
        BlockPos corner = ChipPackerItem.getCorner(packer, minecraft.level);
        if (corner == null) return;

        BlockPos target = corner;
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            target = ChipPackerItem.getTarget(minecraft.level, hit.getBlockPos(), hit.getDirection());
        }
        boolean fits = ChipPacking.fits(corner, target);
        AABB box = AABB.encapsulatingFullBlocks(corner, fits ? target : corner);
        draw(event, minecraft, box.setMaxY(box.minY + HEIGHT).inflate(0.01), fits);
    }

    private static void draw(RenderLevelStageEvent event, Minecraft minecraft, AABB box, boolean fits) {
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), box, fits ? 0.2f : 1, fits ? 0.9f : 0.3f, fits ? 0.75f : 0.2f, 1);
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
