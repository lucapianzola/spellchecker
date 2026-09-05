package edu.isistan.spellchecker.corrector.store;

public interface WordStore {

	void add(String word);

	boolean contains(String word);

	int size();

	String describe();
}
