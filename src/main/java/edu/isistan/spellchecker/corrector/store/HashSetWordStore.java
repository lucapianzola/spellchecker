package edu.isistan.spellchecker.corrector.store;

import java.util.HashSet;
import java.util.Set;

public class HashSetWordStore implements WordStore {

	private final Set<String> words;

	public HashSetWordStore() {
		this.words = new HashSet<String>();
	}

	public HashSetWordStore(int expectedWords) {
		this.words = new HashSet<String>((int) (expectedWords / 0.75f) + 1);
	}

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
		return "HashSet";
	}
}
