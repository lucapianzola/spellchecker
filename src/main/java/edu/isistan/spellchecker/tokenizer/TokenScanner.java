package edu.isistan.spellchecker.tokenizer;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class TokenScanner implements Iterator<String> {

	private static final int END_OF_STREAM = -1;

	private static final int BUFFER_SIZE = 8192;

	private final Reader in;

	private final char[] buffer = new char[BUFFER_SIZE];

	private int bufferPos;
	private int bufferLimit;
	private boolean exhausted;

	private final StringBuilder token = new StringBuilder();

	private int lookahead;

	public TokenScanner(java.io.Reader in) throws IOException {
		if (in == null) {
			throw new IllegalArgumentException("El Reader no puede ser null");
		}
		this.in = in;
		this.lookahead = readChar();
	}

	public static boolean isWordCharacter(int c) {
		return c != END_OF_STREAM && (Character.isLetter(c) || c == '\'');
	}

	public static boolean isWord(String s) {
		if (s == null || s.isEmpty()) {
			return false;
		}
		for (int i = 0; i < s.length(); i++) {
			if (!isWordCharacter(s.charAt(i))) {
				return false;
			}
		}
		return true;
	}

	public boolean hasNext() {
		return lookahead != END_OF_STREAM;
	}

	public String next() {
		if (!hasNext()) {
			throw new NoSuchElementException("No hay mas tokens");
		}
		final boolean wordToken = isWordCharacter(lookahead);
		token.setLength(0);
		while (lookahead != END_OF_STREAM && isWordCharacter(lookahead) == wordToken) {
			token.append((char) lookahead);
			advance();
		}
		return token.toString();
	}

	public void remove() {
		throw new UnsupportedOperationException("TokenScanner es de solo lectura");
	}

	private void advance() {
		try {
			lookahead = readChar();
		} catch (IOException e) {
			throw new UncheckedIOException("Error leyendo el stream de entrada", e);
		}
	}

	private int readChar() throws IOException {
		while (bufferPos >= bufferLimit) {
			if (exhausted) {
				return END_OF_STREAM;
			}
			bufferLimit = in.read(buffer, 0, buffer.length);
			bufferPos = 0;
			if (bufferLimit < 0) {
				exhausted = true;
				bufferLimit = 0;
				return END_OF_STREAM;
			}
		}
		return buffer[bufferPos++];
	}
}
