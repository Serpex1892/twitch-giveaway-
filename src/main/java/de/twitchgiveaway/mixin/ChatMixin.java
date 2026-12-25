package de.twitchgiveaway.mixin;

import de.twitchgiveaway.Giveaway;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ChatMixin {
    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void gw$chat(String message, CallbackInfo ci) {
        // /gw Befehle bleiben lokal und gehen nicht an den Server
        if (message.equals("gw") || message.startsWith("gw ")) {
            ci.cancel();
            Giveaway.command(message);
        }
    }
}
