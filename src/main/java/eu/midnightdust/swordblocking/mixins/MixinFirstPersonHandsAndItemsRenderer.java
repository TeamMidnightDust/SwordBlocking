package eu.midnightdust.swordblocking.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import eu.midnightdust.swordblocking.SwordBlockingClient;
import eu.midnightdust.swordblocking.config.SwordBlockingConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.x split ItemInHandRenderer into FirstPersonHandsAndItems (state extraction) and this renderer,
// which only sees render state. Vanilla's BLOCK use-animation already has a sword-block pose for
// non-shield items, so we just steer the sword hand into that branch.
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class MixinFirstPersonHandsAndItemsRenderer {
    @Shadow
    protected abstract void applyItemArmAttackTransform(PoseStack poseStack, HumanoidArm hand, float swingProgress);

    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void swordBlocking$hideShield(ItemStackRenderState instance, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int outlineColor, Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !SwordBlockingClient.shouldHideShield(player.getMainHandItem(), player.getOffhandItem(), stack)) {
            original.call(instance, poseStack, collector, light, overlay, outlineColor);
        }
    }

    @ModifyExpressionValue(method = "submitArmWithItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;useItemHand:Lnet/minecraft/world/InteractionHand;", ordinal = 1))
    private InteractionHand swordBlocking$changeActiveHand(InteractionHand activeHand) {
        return swordBlocking$canBlock() ? swordBlocking$getBlockingHand(activeHand) : activeHand;
    }

    @Redirect(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getUseAnimation()Lnet/minecraft/world/item/ItemUseAnimation;"))
    private ItemUseAnimation swordBlocking$changeItemAction(ItemStack stack, @Local(argsOnly = true) InteractionHand interactionHand) {
        final ItemUseAnimation defaultUseAction = stack.getUseAnimation();
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && swordBlocking$canBlock()) {
            return swordBlocking$getBlockingHand(player.getUsedItemHand()) == interactionHand ? ItemUseAnimation.BLOCK : defaultUseAction;
        } else {
            return defaultUseAction;
        }
    }

    // ordinal 1 = the generic arm transform applied before the use-animation switch (BLOCK has no custom one)
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V", ordinal = 1, shift = At.Shift.AFTER))
    private void swordBlocking$applySwingOffset(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack, @Local(argsOnly = true, ordinal = 2) float swingProgress, @Local HumanoidArm arm, @Local ItemUseAnimation animation) {
        if (SwordBlockingConfig.enabled && SwordBlockingConfig.blockHitAnimation && animation == ItemUseAnimation.BLOCK) {
            this.applyItemArmAttackTransform(poseStack, arm, swingProgress);
        }
    }

    @Unique
    private static boolean swordBlocking$canBlock() {
        final LocalPlayer player = Minecraft.getInstance().player;
        return player != null && SwordBlockingClient.canEntityBlock(player.getMainHandItem(), player.getOffhandItem());
    }

    @Unique
    private static InteractionHand swordBlocking$getBlockingHand(InteractionHand interactionHand) {
        return interactionHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }
}
