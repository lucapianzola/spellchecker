package edu.isistan.spellchecker.corrector.impl;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import edu.isistan.spellchecker.corrector.Corrector;
import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

/**
 *
 * Un corrector inteligente que utiliza "edit distance" para generar correcciones.
 *
 * La distancia de Levenshtein es el numero minimo de ediciones que se deber
 * realizar a un string para igualarlo a otro. Por edicion se entiende:
 * <ul>
 * <li> insertar una letra
 * <li> borrar una letra
 * <li> cambiar una letra
 * </ul>
 *
 * Una "letra" es un caracter a-z (no contar los apostrofes).
 * Intercambiar letras (thsi -> this) <it>no</it> cuenta como una edicion.
 * <p>
 * Este corrector sugiere palabras que esten a edit distance uno.
 * <p>
 * Estrategia generar y probar: en vez de calcular la matriz de programacion
 * dinamica contra cada una de las 60822 palabras del diccionario, se generan
 * los candidatos a distancia uno y se consulta cada uno. Son n borrados,
 * 25n sustituciones y 26(n+1) inserciones, o sea O(52n) consultas en lugar de
 * O(|D| * n * m) comparaciones. Por eso no hace falta reducir el espacio de
 * busqueda con tecnicas como Locality-Sensitive Hashing: para edit distance
 * uno, generar es mas barato que filtrar.
 */
public class Levenshtein extends Corrector {

	private static final char FIRST_LETTER = 'a';
	private static final char LAST_LETTER = 'z';

	private final Dictionary dict;

	/**
	 * Construye un Levenshtein Corrector usando un Dictionary.
	 * Debe arrojar <code>IllegalArgumentException</code> si el diccionario es null.
	 *
	 * @param dict
	 */
	public Levenshtein(Dictionary dict) {
		if (dict == null) {
			throw new IllegalArgumentException("El diccionario no puede ser null");
		}
		this.dict = dict;
	}

	/**
	 * @param s palabra
	 * @return todas las palabras a erase distance uno
	 */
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

	/**
	 * @param s palabra
	 * @return todas las palabras a substitution distance uno
	 */
	public Set<String> getSubstitutions(String s) {
		Set<String> result = new TreeSet<String>();
		if (s == null) {
			return result;
		}
		for (int i = 0; i < s.length(); i++) {
			for (char c = FIRST_LETTER; c <= LAST_LETTER; c++) {
				// Sustituir una letra por si misma no es una edicion: devolveria
				// la palabra original y la colaria como sugerencia de si misma.
				if (c == s.charAt(i)) {
					continue;
				}
				keepIfWord(result, s.substring(0, i) + c + s.substring(i + 1));
			}
		}
		return result;
	}


	/**
	 * @param s palabra
	 * @return todas las palabras a insert distance uno
	 */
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

	/**
	 * Agrega el candidato al resultado solo si esta en el diccionario.
	 */
	private void keepIfWord(Set<String> result, String candidate) {
		if (dict.isWord(candidate)) {
			result.add(candidate);
		}
	}
}
