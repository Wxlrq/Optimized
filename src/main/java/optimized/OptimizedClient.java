package optimized;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class OptimizedClient implements ClientModInitializer {
    private static boolean enabled = true;
    private static int step;
    private static int originalSlot;
    private static int waitTicks;
    private static BlockPos railPos;

    public static void start() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!enabled || step != 0 || player == null || mc.screen != null) return;
        originalSlot = player.getInventory().getSelectedSlot();
        step = 1;
        waitTicks = 0;
    }

    @Override
    public void onInitializeClient() {
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.optimized.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) {
                enabled = !enabled;
                if (!enabled && step != 0) restoreAndStop(mc.player);
                if (mc.player != null) mc.player.displayClientMessage(Component.literal("Optimized " + (enabled ? "ON" : "OFF")), true);
            }
            tick(mc);
        });
    }

    private static void tick(Minecraft mc) {
        if (step == 0) return;
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            restoreAndStop(player);
            return;
        }
        switch (step) {
            case 1 -> {
                int rail = findRail(player);
                if (rail < 0 || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
                    restoreAndStop(player);
                    return;
                }
                railPos = hit.getBlockPos().relative(hit.getDirection());
                player.getInventory().setSelectedSlot(rail);
                mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                step = 2;
                waitTicks = 0;
            }
            case 2 -> {
                if (railPos != null && mc.level.getBlockState(railPos).getBlock() instanceof BaseRailBlock) step = 3;
                else if (++waitTicks > 5) restoreAndStop(player);
            }
            case 3 -> {
                int cart = findItem(player, Items.TNT_MINECART);
                if (cart >= 0 && railPos != null && mc.level.getBlockState(railPos).getBlock() instanceof BaseRailBlock) {
                    player.getInventory().setSelectedSlot(cart);
                    BlockHitResult onRail = new BlockHitResult(Vec3.atCenterOf(railPos), Direction.UP, railPos, false);
                    mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, onRail);
                }
                step = 4;
            }
            case 4 -> restoreAndStop(player);
            default -> restoreAndStop(player);
        }
    }

    private static void restoreAndStop(LocalPlayer player) {
        if (player != null && step != 0) player.getInventory().setSelectedSlot(originalSlot);
        step = 0;
        waitTicks = 0;
        railPos = null;
    }

    private static int findRail(LocalPlayer player) {
        for (Item item : new Item[]{Items.RAIL, Items.POWERED_RAIL, Items.DETECTOR_RAIL, Items.ACTIVATOR_RAIL}) {
            int slot = findItem(player, item);
            if (slot >= 0) return slot;
        }
        return -1;
    }
    private static int findItem(LocalPlayer player, Item item) {
        for (int i = 0; i < 9; i++) if (player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }
}
