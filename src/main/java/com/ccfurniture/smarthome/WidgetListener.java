package com.ccfurniture.smarthome;

/** Told when somebody uses a computer-made widget on a HomeView (the CC: Tweaked peripheral turns it into an event). */
public interface WidgetListener {
	/** @param action toggle, press, value, playpause, previous, next or volume; @param value a Boolean, Integer or null */
	void onWidgetEvent(String widgetId, String action, Object value);
}
