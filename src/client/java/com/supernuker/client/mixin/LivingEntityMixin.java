package com.supernuker.client.mixin;

import com.supernuker.client.config.ConfigManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
class LivingEntityMixin {
    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"), cancellable = true)
    private void supernukerHideLocalSwing(InteractionHand hand, boolean sendToSwingingEntity, CallbackInfo info) {
        if ((Object) this instanceof LocalPlayer && ConfigManager.get().noSwingEnabled) {
            info.cancel();
        }
    }
}