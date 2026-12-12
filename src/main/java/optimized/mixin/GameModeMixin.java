package optimized.mixin;
import optimized.OptimizedClient;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MultiPlayerGameMode.class)
public class GameModeMixin {
    @Inject(method = "releaseUsingItem", at = @At("HEAD"))
    private void optimized$onRelease(Player player, CallbackInfo ci) {
        if (player.getUseItem().getItem() instanceof BowItem && player.getTicksUsingItem() >= 3) OptimizedClient.start();
    }
}
