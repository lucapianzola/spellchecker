package edu.isistan.spellchecker.corrector.store;

import java.util.HashSet;
import java.util.Set;

/**
 * Implementacion por defecto: tabla de hash.
 * <p>
 * add y contains son O(1) en caso promedio y O(n) en el peor caso teorico
 * (todas las claves colisionando). Desde Java 8 los buckets degenerados se
 * convierten en arboles rojo-negro, con lo que el peor caso real es O(log n).
 */
public class HashSetWordStore implements WordStore {

	private final Set<String> words;

	public HashSetWordStore() {
		this.words = new HashSet<String>();
	}

	/**
	 * @param expectedWords cantidad esperada de palabras, para dimensionar la
	 *        tabla de entrada y evitar rehashing durante la carga
	 */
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
