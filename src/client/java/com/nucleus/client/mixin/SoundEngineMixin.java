package com.nucleus.client.mixin;

import com.nucleus.NucleusLog;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.nucleus.client.divan.DetectorMute;

/**
 * Metal-detector mute, done purely in the local sound engine: the server's
 * packets are received and handled exactly as vanilla does, only the
 * harp ding is not played out loud. Same effect as turning a volume
 * slider down, so nothing about client-server communication changes.
 */
@Mixin(SoundEngine.class)
public class SoundEngineMixin {
	@Inject(method = "play", at = @At("HEAD"), cancellable = true)
	private void nucleus$muteDetector(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		try {
			if (DetectorMute.shouldMute(sound)) {
				cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}
}
