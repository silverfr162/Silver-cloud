package sliverclient.com.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sliverclient.com.client.Config;
import sliverclient.com.client.SilverClientClient;

@Mixin(GameRenderer.class)
public class ZoomMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void silver$zoom(Camera camera, float delta, boolean useSetting, CallbackInfoReturnable<Float> cir) {
		if (useSetting && Config.on("Zoom") && SilverClientClient.zoomKey.isDown()) {
			cir.setReturnValue(cir.getReturnValueF() / 4.0F);
		}
	}
}
