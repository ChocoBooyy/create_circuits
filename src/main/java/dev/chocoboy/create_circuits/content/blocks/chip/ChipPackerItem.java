package dev.chocoboy.create_circuits.content.blocks.chip;

import dev.chocoboy.create_circuits.content.blocks.base.CircuitBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;


public class ChipPackerItem extends Item {

    public ChipPackerItem(Properties properties) {
        super(properties);
    }

    public static BlockPos getTarget(Level level, BlockPos clicked, Direction face) {
        return level.getBlockState(clicked).getBlock() instanceof CircuitBlock ? clicked : clicked.relative(face);
    }

    @Nullable
    public static BlockPos getCorner(ItemStack packer, Level level) {
        GlobalPos corner = packer.get(CircuitsComponents.PACKER_CORNER.get());
        return corner != null && corner.dimension() == level.dimension() ? corner.pos() : null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack packer = context.getItemInHand();
        if (player.isSecondaryUseActive()) {
            clear(packer, player);
            return InteractionResult.CONSUME;
        }

        BlockPos target = getTarget(level, context.getClickedPos(), context.getClickedFace());
        BlockPos corner = getCorner(packer, level);
        if (corner == null) {
            select(packer, level, target);
            tell(player, ChipItem.text("corner"));
        } else if (!ChipPacking.fits(corner, target)) {
            select(packer, level, target);
            fail(player, ChipItem.text("error.too_large", ChipDesign.MAX_SIZE, ChipDesign.MAX_SIZE));
        } else {
            pack(packer, player, level, corner, target, context.getHorizontalDirection().getOpposite());
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack packer = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !packer.has(CircuitsComponents.PACKER_CORNER.get())) return InteractionResult.PASS;
        if (!level.isClientSide()) clear(packer, player);
        return InteractionResult.SUCCESS;
    }

    private static void select(ItemStack packer, Level level, BlockPos corner) {
        packer.set(CircuitsComponents.PACKER_CORNER.get(), GlobalPos.of(level.dimension(), corner));
    }

    private static void clear(ItemStack packer, Player player) {
        packer.remove(CircuitsComponents.PACKER_CORNER.get());
        tell(player, ChipItem.text("cleared"));
    }

    private static void pack(ItemStack packer, Player player, Level level, BlockPos corner, BlockPos target, Direction facing) {
        ChipPacking.Result result = ChipPacking.pack(level, corner, target, facing);
        if (result.design() == null) {
            fail(player, result.error());
            return;
        }
        ItemStack blank = findBlank(player);
        if (blank.isEmpty() && !player.hasInfiniteMaterials()) {
            fail(player, ChipItem.text("error.no_blank"));
            return;
        }
        // Keep the name of a renamed blank chip
        ItemStack chip = blank.isEmpty() ? CircuitsBlocks.CUSTOM_CHIP.toStack() : blank.copyWithCount(1);
        chip.set(CircuitsComponents.CHIP_DESIGN.get(), result.design());
        blank.consume(1, player);
        packer.remove(CircuitsComponents.PACKER_CORNER.get());
        if (!player.getInventory().add(chip)) player.drop(chip, false, Prediction.SERVER_ONLY);
        level.playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.7f, 1.2f);
        tell(player, describe(result.design()));
    }

    private static Component describe(ChipDesign design) {
        MutableComponent message = ChipItem.text("packed", design.size());
        for (boolean outputs : new boolean[] {false, true}) {
            MutableComponent sides = ChipItem.listSides(design, outputs);
            if (sides != null) message.append(". ").append(ChipItem.text(outputs ? "outputs" : "inputs", sides));
        }
        return message;
    }

    private static ItemStack findBlank(Player player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(CircuitsBlocks.CUSTOM_CHIP.asItem()) && !stack.has(CircuitsComponents.CHIP_DESIGN.get())) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static void tell(Player player, Component message) {
        player.sendOverlayMessage(message);
    }

    private static void fail(Player player, MutableComponent message) {
        tell(player, message.withStyle(ChatFormatting.RED));
    }

    private static void fail(Player player, Component message) {
        fail(player, message.copy());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
