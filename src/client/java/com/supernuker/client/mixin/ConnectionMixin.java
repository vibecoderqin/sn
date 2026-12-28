package com.supernuker.client.mixin;

import com.supernuker.client.config.ConfigManager;
import com.supernuker.client.config.NoSwingMode;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
class ConnectionMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"), cancellable = true)
    private void supernukerSuppressSwingPacket(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo info) {
        if (packet instanceof ServerboundSwingPacket && ConfigManager.get().noSwingEnabled
                && ConfigManager.get().noSwing == NoSwingMode.SERVER_SIDE) {
            info.cancel();
        }
    }
}