package eu.midnightdust.swordblocking.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import eu.midnightdust.swordblocking.config.SwordBlockingConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FirstPersonHandsAndItems.class)
public abstract class MixinFirstPersonHandsAndItems {
    @WrapMethod(method = "itemUsed")
    private void swordBlocking$disableEquipAnimation(InteractionHand hand, Operation<Void> original) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (!SwordBlockingConfig.disableUseEquipAnimation || player == null || !player.isUsingItem()) {
            original.call(hand);
        }
    }
}
