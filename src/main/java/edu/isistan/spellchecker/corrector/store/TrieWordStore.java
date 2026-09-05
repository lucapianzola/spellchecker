package edu.isistan.spellchecker.corrector.store;

import java.util.HashMap;
import java.util.Map;

/**
 * Arbol de prefijos (trie).
 * <p>
 * Cada nodo representa un prefijo y guarda a sus hijos en un arreglo denso de
 * 27 posiciones: 'a' a 'z' en el indice c - 'a', y el apostrofe en el 26. Ese
 * es el camino rapido y cubre el 100 por ciento de dictionary.txt.
 * <p>
 * Un arreglo de 26 seria incorrecto: TokenScanner.isWordCharacter acepta
 * cualquier Character.isLetter, o sea tambien letras acentuadas, griegas o
 * cirilicas. Para esos casos cada nodo tiene un mapa de overflow que se
 * instancia solo si aparece un caracter fuera del rango rapido.
 * <p>
 * Tanto el arreglo como el mapa se crean de forma perezosa. Sin eso, las
 * decenas de miles de hojas del trie reservarian un arreglo de 27 punteros
 * cada una para no usarlo nunca.
 */
public class TrieWordStore implements WordStore {

	private static final int FAST_ALPHABET = 27;
	private static final int APOSTROPHE_INDEX = 26;

	private final TrieNode root = new TrieNode();
	private int words = 0;

	public void add(String word) {
		TrieNode node = root;
		for (int i = 0; i < word.length(); i++) {
			node = node.childFor(word.charAt(i), true);
		}
		if (!node.terminal) {
			node.terminal = true;
			words++;
		}
	}

	public boolean contains(String word) {
		TrieNode node = find(word);
		return node != null && node.terminal;
	}

	public int size() {
		return words;
	}

	public String describe() {
		return "Trie";
	}

	/**
	 * Consulta por prefijo. Es la operacion que justifica al trie: ninguna de
	 * las implementaciones basadas en Set puede responderla mejor que
	 * recorriendo el diccionario entero.
	 *
	 * @param prefix prefijo normalizado
	 * @return true si alguna palabra del diccionario empieza con ese prefijo
	 */
	public boolean hasPrefix(String prefix) {
		return find(prefix) != null;
	}

	/**
	 * @return la cantidad de nodos del trie, para el analisis de memoria
	 */
	public int countNodes() {
		return root.countNodes();
	}

	private TrieNode find(String s) {
		TrieNode node = root;
		for (int i = 0; i < s.length(); i++) {
			node = node.childFor(s.charAt(i), false);
			if (node == null) {
				return null;
			}
		}
		return node;
	}

	private static int fastIndex(char c) {
		if (c >= 'a' && c <= 'z') {
			return c - 'a';
		}
		if (c == '\'') {
			return APOSTROPHE_INDEX;
		}
		return -1;
	}

	private static final class TrieNode {

		private TrieNode[] fast;
		private Map<Character, TrieNode> overflow;
		private boolean terminal;

		/**
		 * @param create si es true crea el hijo cuando no existe
		 * @return el hijo correspondiente, o null si no existe y create es false
		 */
		TrieNode childFor(char c, boolean create) {
			int index = fastIndex(c);
			if (index >= 0) {
				if (fast == null) {
					if (!create) {
						return null;
					}
					fast = new TrieNode[FAST_ALPHABET];
				}
				if (fast[index] == null && create) {
					fast[index] = new TrieNode();
				}
				return fast[index];
			}
			if (overflow == null) {
				if (!create) {
					return null;
				}
				overflow = new HashMap<Character, TrieNode>(4);
			}
			TrieNode child = overflow.get(Character.valueOf(c));
			if (child == null && create) {
				child = new TrieNode();
				overflow.put(Character.valueOf(c), child);
			}
			return child;
		}

		int countNodes() {
			int total = 1;
			if (fast != null) {
				for (int i = 0; i < fast.length; i++) {
					if (fast[i] != null) {
						total += fast[i].countNodes();
					}
				}
			}
			if (overflow != null) {
				for (TrieNode child : overflow.values()) {
					total += child.countNodes();
				}
			}
			return total;
		}
	}
}
