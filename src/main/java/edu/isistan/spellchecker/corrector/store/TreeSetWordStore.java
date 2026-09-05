package edu.isistan.spellchecker.corrector.store;

import java.util.Set;
import java.util.TreeSet;

public class TreeSetWordStore implements WordStore {

	private final Set<String> words = new TreeSet<String>();

	public void add(String word) {
		words.add(word);
	}

	public boolean contains(String word) {
		return words.contains(word);
	}

	public int size() {
		return words.size();
	}

	public String describe() {
		return "TreeSet";
	}
}
