package com.ccfurniture.remote;

/** The remote's buttons and the key each one is on a computer (CC: Tweaked uses GLFW key codes). */
public enum RemoteButton {
	UP("up", 265), DOWN("down", 264), LEFT("left", 263), RIGHT("right", 262),
	BACK("back", 259),           // keys.backspace
	HOME("home", 340),           // keys.leftShift
	PAUSE("pause", 258),         // keys.tab
	SETTINGS("settings", 332),   // keys.numPadMultiply, plus a "*" char event
	CLICK("click", 257);         // keys.enter

	public final String id;
	public final int key;

	RemoteButton(String id, int key) {
		this.id = id;
		this.key = key;
	}

	/** Holding one of these repeats it, like a held key. */
	public boolean repeats() { return ordinal() <= BACK.ordinal(); }
}
