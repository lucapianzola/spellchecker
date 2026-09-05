package edu.isistan.spellchecker.corrector.impl;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import edu.isistan.spellchecker.corrector.Corrector;
import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

public class Levenshtein extends Corrector {

	private static final char FIRST_LETTER = 'a';
	private static final char LAST_LETTER = 'z';

	private final Dictionary dict;

	public Levenshtein(Dictionary dict) {
		if (dict == null) {
			throw new IllegalArgumentException("El diccionario no puede ser null");
		}
		this.dict = dict;
	}

	Set<String> getDeletions(String s) {
		Set<String> result = new TreeSet<String>();
		if (s == null) {
			return result;
		}
		for (int i = 0; i < s.length(); i++) {
			keepIfWord(result, s.substring(0, i) + s.substring(i + 1));
		}
		return result;
	}

	public Set<String> getSubstitutions(String s) {
		Set<String> result = new TreeSet<String>();
		if (s == null) {
			return result;
		}
		for (int i = 0; i < s.length(); i++) {
			for (char c = FIRST_LETTER; c <= LAST_LETTER; c++) {
				if (c == s.charAt(i)) {
					continue;
				}
				keepIfWord(result, s.substring(0, i) + c + s.substring(i + 1));
			}
		}
		return result;
	}

	public Set<String> getInsertions(String s) {
		Set<String> result = new TreeSet<String>();
		if (s == null) {
			return result;
		}
		for (int i = 0; i <= s.length(); i++) {
			for (char c = FIRST_LETTER; c <= LAST_LETTER; c++) {
				keepIfWord(result, s.substring(0, i) + c + s.substring(i));
			}
		}
		return result;
	}

	public Set<String> getCorrections(String wrong) {
		if (!TokenScanner.isWord(wrong)) {
			throw new IllegalArgumentException("No es una palabra valida: " + wrong);
		}
		String lower = wrong.toLowerCase(Locale.ROOT);
		Set<String> suggestions = new TreeSet<String>();
		suggestions.addAll(getDeletions(lower));
		suggestions.addAll(getSubstitutions(lower));
		suggestions.addAll(getInsertions(lower));
		return matchCase(wrong, suggestions);
	}

	private void keepIfWord(Set<String> result, String candidate) {
		if (dict.isWord(candidate)) {
			result.add(candidate);
		}
	}
}
