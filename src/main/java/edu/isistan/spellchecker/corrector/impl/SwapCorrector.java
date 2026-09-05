package edu.isistan.spellchecker.corrector.impl;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import edu.isistan.spellchecker.corrector.Corrector;
import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

public class SwapCorrector extends Corrector {

	private final Dictionary dict;

	public SwapCorrector(Dictionary dict) {
		if (dict == null) {
			throw new IllegalArgumentException("El diccionario no puede ser null");
		}
		this.dict = dict;
	}

	public Set<String> getCorrections(String wrong) {
		if (!TokenScanner.isWord(wrong)) {
			throw new IllegalArgumentException("No es una palabra valida: " + wrong);
		}
		String lower = wrong.toLowerCase(Locale.ROOT);
		Set<String> suggestions = new TreeSet<String>();
		char[] letters = lower.toCharArray();
		for (int i = 0; i + 1 < letters.length; i++) {
			swap(letters, i);
			String candidate = new String(letters);
			if (!candidate.equals(lower) && dict.isWord(candidate)) {
				suggestions.add(candidate);
			}
			swap(letters, i);
		}
		return matchCase(wrong, suggestions);
	}

	private static void swap(char[] letters, int i) {
		char tmp = letters[i];
		letters[i] = letters[i + 1];
		letters[i + 1] = tmp;
	}
}
