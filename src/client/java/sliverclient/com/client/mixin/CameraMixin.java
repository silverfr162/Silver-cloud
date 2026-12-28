package sliverclient.com.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import sliverclient.com.client.SilverClientClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public class CameraMixin {
	@ModifyArgs(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0), require = 0)
	private void silver$freelook(Args args) {
		if (SilverClientClient.freelooking) {
			args.set(0, SilverClientClient.lookYaw);
			args.set(1, SilverClientClient.lookPitch);
		}
	}
}
