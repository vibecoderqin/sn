package com.supernuker.client.mixin;

import com.supernuker.client.SuperNukerClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
class MinecraftMixin {
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void supernukerKeepProgress(boolean down, CallbackInfo info) {
        if (SuperNukerClient.engine().isMiningProgressively()) {
            info.cancel();
        }
    }
}