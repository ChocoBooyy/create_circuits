package dev.chocoboy.create_circuits.gametest.create;

import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.compat.create.tools.GoggleLines;
import dev.chocoboy.create_circuits.gametest.CircuitBench;
import dev.chocoboy.create_circuits.gametest.CircuitsTestMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CircuitsTestMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateBlockChecks {

    @GameTest(template = "platform")
    public static void createBlocksAreComplete(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var holder : CreateCompat.getBlocks()) {
            String id = holder.getId().toString();
            Block block = holder.get();
            helper.setBlock(CircuitBench.CENTER, block);
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), level,
                helper.absolutePos(CircuitBench.CENTER), helper.getBlockEntity(CircuitBench.CENTER));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), id + " drops " + drops);
            helper.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(block.defaultBlockState()),
                id + " cannot be mined with a pickaxe");
            helper.assertTrue(level.getRecipeManager().byKey(holder.getId()).orElseThrow().value()
                .getResultItem(level.registryAccess()).is(block.asItem()), "no recipe for " + id);
            helper.assertTrue(level.getServer().getAdvancements()
                .get(holder.getId().withPrefix("recipes/redstone/")) != null, "recipe of " + id + " never unlocks");
            helper.assertTrue(Language.getInstance().has(block.getDescriptionId() + ".tooltip"), "no tooltip for " + id);

            var player = CreateToolGameTests.wrench(helper, CircuitBench.CENTER, Direction.UP, true);
            helper.assertBlockPresent(Blocks.AIR, CircuitBench.CENTER);
            helper.assertValueEqual(player.getInventory().countItem(block.asItem()), 1, "picked up " + id);
        }
        helper.succeed();
    }

    static List<String> goggles(GameTestHelper helper, BlockPos pos) {
        var registries = helper.getLevel().registryAccess();
        var server = helper.getBlockEntity(pos);
        var client = server.getType().create(server.getBlockPos(), server.getBlockState());
        client.handleUpdateTag(server.getUpdateTag(registries), registries);
        return ((GoggleLines) client).getGoggleLines().stream().map(Component::getString).toList();
    }
}
