package sliverclient.com.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import sliverclient.com.client.SilverClientClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class TurnMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true, require = 0)
	private void silver$freelook(double yaw, double pitch, CallbackInfo ci) {
		if (SilverClientClient.freelooking && (Object) this instanceof LocalPlayer) {
			SilverClientClient.lookYaw += (float) yaw * 0.15F;
			SilverClientClient.lookPitch = Math.max(-90F, Math.min(90F, SilverClientClient.lookPitch + (float) pitch * 0.15F));
			ci.cancel();
		}
	}
}
