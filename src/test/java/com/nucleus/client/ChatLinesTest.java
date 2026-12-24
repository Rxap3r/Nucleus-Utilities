package com.nucleus.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which chat lines "Hide Metal Detector finds" hides. */
class ChatLinesTest {
	@Test
	void detectorFindsAreRecognised() {
		assertTrue(ChatLines.isDetectorFind("You found Flawed Jade Gemstone with your Metal Detector!"));
		assertTrue(ChatLines.isDetectorFind("You found Scavenged Lapis Sword with your Metal Detector!"));
		assertTrue(ChatLines.isDetectorFind("You found 2x Mithril Powder with your Titanium Metal Detector!"));
	}

	@Test
	void otherLinesStay() {
		assertFalse(ChatLines.isDetectorFind("Steve: You found Jade with your Metal Detector!"));
		assertFalse(ChatLines.isDetectorFind("You found a Jade Crystal!"));
		assertFalse(ChatLines.isDetectorFind("TREASURE: 12.3m"));
		assertFalse(ChatLines.isDetectorFind(null));
	}

	@Test
	void pickItUpLine() {
		assertTrue(ChatLines.isPickItUp("PICK IT UP!"));
		assertTrue(ChatLines.isPickItUp("  PICK IT UP!  "));
		assertFalse(ChatLines.isPickItUp("Steve: pick it up"));
		assertFalse(ChatLines.isPickItUp("You found Jade with your Metal Detector!"));
		assertFalse(ChatLines.isPickItUp(null));
	}

	@Test
	void npcTalkInTheHollowsIsHiddenNothingElse() {
		assertTrue(ChatLines.isHollowsNpcTalk("[NPC] King Yolkar: Well done, you brought me the Goblin Egg!", true));
		assertTrue(ChatLines.isHollowsNpcTalk("  [NPC] Goblin Queen: Get out of my den!", true));
		assertFalse(ChatLines.isHollowsNpcTalk("[NPC] King Yolkar: Well done!", false));
		assertFalse(ChatLines.isHollowsNpcTalk("You placed the Jade Crystal!", true));
		assertFalse(ChatLines.isHollowsNpcTalk("[MVP+] Someone: [NPC] fake", true));
		assertFalse(ChatLines.isHollowsNpcTalk(null, true));
	}

	@Test
	void protectedAreaLine() {
		assertTrue(ChatLines.isNoBreakLine("A magical force surrounding this area prevents you from breaking blocks!"));
		assertFalse(ChatLines.isNoBreakLine("[MVP+] Steve: a magical force surrounding this area prevents you from breaking blocks!"));
		assertFalse(ChatLines.isNoBreakLine("You need a tool with a Breaking Power of 7 to mine Jade Gemstone Block!"));
		assertFalse(ChatLines.isNoBreakLine(null));
	}
}
