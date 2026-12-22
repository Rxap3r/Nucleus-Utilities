package com.nucleus.client.sound;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import javax.sound.sampled.AudioFormat;

import org.junit.jupiter.api.Test;

/** Volume maths for custom .wav files, 8-bit (unsigned) ones included. */
class SystemAudioTest {
	private static final AudioFormat U8 = new AudioFormat(22050, 8, 1, false, false);
	private static final AudioFormat S16 = new AudioFormat(22050, 16, 1, true, false);

	@Test
	void eightBitScalesAroundItsMiddle() {
		byte[] pcm = { (byte) 128, (byte) 168, 88 };
		assertArrayEquals(new byte[] { (byte) 128, (byte) 148, 108 }, SystemAudio.scalePcm(pcm, U8, 0.5));
		// Twice as loud, cut off at the ends instead of wrapping round.
		assertArrayEquals(new byte[] { (byte) 128, (byte) 208, 48 }, SystemAudio.scalePcm(pcm, U8, 2.0));
		assertArrayEquals(new byte[] { (byte) 128, (byte) 255, 0 }, SystemAudio.scalePcm(pcm, U8, 4.0));
	}

	@Test
	void eightBitSilenceStaysSilent() {
		byte[] silence = { (byte) 128, (byte) 128 };
		assertEquals(0.0, SystemAudio.peakFraction(silence, U8));
		assertArrayEquals(silence, SystemAudio.normalizePcm(silence, U8));
	}

	@Test
	void sixteenBitIsUnchangedByTheFix() {
		byte[] pcm = { 0, 0, 0, 0x40, 0, (byte) 0xC0 };
		assertEquals(0.5, SystemAudio.peakFraction(pcm, S16));
		assertArrayEquals(new byte[] { 0, 0, 0, 0x20, 0, (byte) 0xE0 }, SystemAudio.scalePcm(pcm, S16, 0.5));
	}
}
