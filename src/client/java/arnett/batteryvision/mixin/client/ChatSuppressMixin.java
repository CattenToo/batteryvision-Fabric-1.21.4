package arnett.batteryvision.mixin.client;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ChatSuppressMixin {
    @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true)
    private void onSendMessage(Text message, boolean overlay, CallbackInfo ci) {
        // stops "shader loaded" or toggled from showing in chat
        if (message.getString().startsWith("Toggled shaders to") || message.getString().startsWith("Shaders disabled"))
            ci.cancel();

    }
}
