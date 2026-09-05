package edu.isistan.spellchecker.corrector.impl;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import edu.isistan.spellchecker.corrector.Corrector;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

import java.io.*;

public class FileCorrector extends Corrector {

	public static class FormatException extends Exception {

		private static final long serialVersionUID = 1L;

		public FormatException(String msg) {
			super(msg);
		}
	}

	private final Map<String, Set<String>> corrections = new HashMap<String, Set<String>>();

	public FileCorrector(Reader r) throws IOException, FormatException {
		if (r == null) {
			throw new IllegalArgumentException("El Reader no puede ser null");
		}
		BufferedReader reader = (r instanceof BufferedReader)
				? (BufferedReader) r
				: new BufferedReader(r);

		String line;
		int lineNumber = 0;
		while ((line = reader.readLine()) != null) {
			lineNumber++;
			String trimmed = line.trim();
			if (trimmed.isEmpty()) {
				continue;
			}
			int comma = trimmed.indexOf(',');
			if (comma < 0) {
				throw new FormatException("Linea " + lineNumber + ": falta la coma -> " + line);
			}
			if (trimmed.indexOf(',', comma + 1) >= 0) {
				throw new FormatException("Linea " + lineNumber + ": mas de una coma -> " + line);
			}
			String wrong = trimmed.substring(0, comma).trim();
			String suggestion = trimmed.substring(comma + 1).trim();
			if (wrong.isEmpty()) {
				throw new FormatException("Linea " + lineNumber + ": palabra vacia -> " + line);
			}
			if (suggestion.isEmpty()) {
				throw new FormatException("Linea " + lineNumber + ": correccion vacia -> " + line);
			}
			addCorrection(wrong, suggestion);
		}
	}

	public static FileCorrector make(String filename) throws IOException, FormatException {
		Reader r = new FileReader(filename);
		FileCorrector fc;
		try {
			fc = new FileCorrector(r);
		} finally {
			if (r != null) { r.close(); }
		}
		return fc;
	}

	public Set<String> getCorrections(String wrong) {
		if (!TokenScanner.isWord(wrong)) {
			throw new IllegalArgumentException("No es una palabra valida: " + wrong);
		}
		Set<String> suggestions = corrections.get(normalize(wrong));
		if (suggestions == null) {
			return new TreeSet<String>();
		}
		return matchCase(wrong, suggestions);
	}

	private void addCorrection(String wrong, String suggestion) {
		String key = normalize(wrong);
		Set<String> suggestions = corrections.get(key);
		if (suggestions == null) {
			suggestions = new TreeSet<String>();
			corrections.put(key, suggestions);
		}
		suggestions.add(normalize(suggestion));
	}

	private static String normalize(String s) {
		return s.toLowerCase(Locale.ROOT);
	}
}
