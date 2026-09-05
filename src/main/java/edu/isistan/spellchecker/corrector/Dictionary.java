package edu.isistan.spellchecker.corrector;

import java.io.*;
import java.util.Locale;

import edu.isistan.spellchecker.corrector.store.HashSetWordStore;
import edu.isistan.spellchecker.corrector.store.WordStore;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

public class Dictionary {

	private final WordStore store;

	public Dictionary(TokenScanner ts) throws IOException {
		this(ts, new HashSetWordStore());
	}

	public Dictionary(TokenScanner ts, WordStore store) throws IOException {
		if (ts == null) {
			throw new IllegalArgumentException("El TokenScanner no puede ser null");
		}
		if (store == null) {
			throw new IllegalArgumentException("El WordStore no puede ser null");
		}
		this.store = store;
		while (ts.hasNext()) {
			String token = ts.next();
			if (TokenScanner.isWord(token)) {
				store.add(normalize(token));
			}
		}
	}

	public static Dictionary make(String filename) throws IOException {
		Reader r = new FileReader(filename);
		Dictionary d = new Dictionary(new TokenScanner(r));
		r.close();
		return d;
	}

	public static Dictionary make(String filename, WordStore store) throws IOException {
		Reader r = new FileReader(filename);
		try {
			return new Dictionary(new TokenScanner(r), store);
		} finally {
			r.close();
		}
	}

	public int getNumWords() {
		return store.size();
	}

	public boolean isWord(String word) {
		if (!TokenScanner.isWord(word)) {
			return false;
		}
		return store.contains(normalize(word));
	}

	private static String normalize(String word) {
		return word.toLowerCase(Locale.ROOT);
	}
}
