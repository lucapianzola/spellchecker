package edu.isistan.spellchecker.corrector.store;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lista contigua ordenada con busqueda binaria.
 * <p>
 * La carga es en dos fases: add solo apendea (O(1) amortizado) y la lista se
 * ordena y deduplica una sola vez, de forma perezosa, en la primera consulta.
 * Ordenar en cada insercion costaria O(n) por el corrimiento del arreglo, es
 * decir O(n^2) para construir el diccionario completo.
 * <p>
 * Se incluye como linea de base para el informe. La variante ingenua, sin
 * ordenar y con contains lineal, es O(n) por consulta y O(n^2) para construir
 * con deduplicacion: sobre las 60822 palabras de dictionary.txt no termina en
 * un tiempo razonable, por eso no se mide.
 */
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

	/**
	 * Ordena y elimina duplicados. Idempotente: solo hace trabajo si hubo
	 * inserciones desde la ultima consulta.
	 */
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
