package edu.isistan.spellchecker.corrector.store;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ArrayListWordStore implements WordStore {

	private final List<String> words = new ArrayList<String>();
	private boolean dirty = false;

	public void add(String word) {
		words.add(word);
		dirty = true;
	}

	public boolean contains(String word) {
		compact();
		return Collections.binarySearch(words, word) >= 0;
	}

	public int size() {
		compact();
		return words.size();
	}

	public String describe() {
		return "ArrayList ordenado";
	}

	private void compact() {
		if (!dirty) {
			return;
		}
		Collections.sort(words);
		int write = 0;
		for (int read = 0; read < words.size(); read++) {
			String current = words.get(read);
			if (write == 0 || !current.equals(words.get(write - 1))) {
				words.set(write, current);
				write++;
			}
		}
		while (words.size() > write) {
			words.remove(words.size() - 1);
		}
		dirty = false;
	}
}
