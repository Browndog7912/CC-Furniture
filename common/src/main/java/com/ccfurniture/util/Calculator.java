package com.ccfurniture.util;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * The HomeView's pocket calculator. Keys: 0-9 . + - * / = % C (clear), '&lt;' (delete a digit) and 'n' (change sign).
 * Like a pocket calculator it works left to right: 2 + 3 * 4 = 20.
 */
public final class Calculator {
	private static final MathContext MATH = new MathContext(12);
	private static final int MAX_DIGITS = 12;

	private String entry = "0";
	private BigDecimal total = BigDecimal.ZERO;
	private char op;
	/** Digits are being added to the entry (otherwise the next digit starts a new number). */
	private boolean typing;
	/** A second number has been given since the operator was pressed. */
	private boolean given;
	private boolean error;

	public String display() { return error ? "Error" : entry; }

	/** The waiting operator, or 0. */
	public char operator() { return op; }

	public void press(char key) {
		if (key == 'C') { clear(); return; }
		if (error) {
			if (!(key >= '0' && key <= '9' || key == '.')) return;
			clear();
		}
		if (key >= '0' && key <= '9') digit(key);
		else if (key == '.') {
			if (!typing) start("0");
			if (entry.indexOf('.') < 0) entry += ".";
			given = true;
		} else if (key == '<') {
			if (!typing) return;
			entry = entry.substring(0, entry.length() - 1);
			if (entry.isEmpty() || entry.equals("-")) entry = "0";
		} else if (key == 'n') {
			if (op != 0 && !given) {
				start("-0");
				given = true;
			} else if (entry.startsWith("-")) entry = entry.substring(1);
			else if (!entry.equals("0")) entry = "-" + entry;
		} else if (key == '%') {
			BigDecimal v = value().movePointLeft(2);
			if (op == '+' || op == '-') v = total.multiply(v, MATH);       // 200 + 10% adds 20
			show(v);
			given = true;
		} else if (key == '+' || key == '-' || key == '*' || key == '/') {
			if (op == 0) total = value();
			else if (given && !apply()) return;
			op = key;
			typing = false;
			given = false;
		} else if (key == '=') {
			if (op == 0) { typing = false; return; }
			if (!apply()) return;
			op = 0;
			given = false;
		}
	}

	private void clear() {
		entry = "0";
		total = BigDecimal.ZERO;
		op = 0;
		typing = given = error = false;
	}

	private void start(String text) {
		entry = text;
		typing = true;
	}

	private void digit(char d) {
		if (!typing) start("0");
		given = true;
		if (entry.equals("0")) entry = String.valueOf(d);
		else if (entry.equals("-0")) entry = "-" + d;
		else if (entry.chars().filter(Character::isDigit).count() < MAX_DIGITS) entry += d;
	}

	private BigDecimal value() { return new BigDecimal(entry.endsWith(".") ? entry.substring(0, entry.length() - 1) : entry); }

	private boolean apply() {
		BigDecimal b = value();
		if (op == '/' && b.signum() == 0) {
			error = true;
			return false;
		}
		BigDecimal r = switch (op) {
			case '+' -> total.add(b, MATH);
			case '-' -> total.subtract(b, MATH);
			case '*' -> total.multiply(b, MATH);
			default -> total.divide(b, MATH);
		};
		total = r;
		show(r);
		return !error;
	}

	private void show(BigDecimal v) {
		typing = false;
		if (v.signum() == 0) { entry = "0"; return; }
		v = v.round(MATH).stripTrailingZeros();
		int magnitude = v.precision() - v.scale();      // digits before the point
		if (magnitude > 100 || magnitude < -100) { error = true; return; }
		entry = magnitude > 15 || magnitude < -9 ? v.toString() : v.toPlainString();
	}
}
