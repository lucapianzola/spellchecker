package edu.isistan.spellchecker.corrector.store;

import java.util.Set;
import java.util.TreeSet;

/**
 * Arbol rojo-negro balanceado.
 * <p>
 * add y contains son O(log n) garantizado, pero cada paso del descenso es una
 * comparacion completa de Strings y un salto de puntero a un nodo que
 * probablemente no este en cache. Mantiene las palabras ordenadas, cosa que
 * este spellchecker no necesita.
 */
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
