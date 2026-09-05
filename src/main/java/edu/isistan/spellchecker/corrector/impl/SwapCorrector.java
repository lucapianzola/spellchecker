package edu.isistan.spellchecker.corrector.impl;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import edu.isistan.spellchecker.corrector.Corrector;
import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

/**
 * Este corrector sugiere correciones cuando dos letras adyacentes han sido cambiadas.
 * <p>
 * Un error comun es cambiar las letras de orden, e.g.
 * "with" -> "wiht". Este corrector intenta dectectar palabras con exactamente un swap.
 * <p>
 * Por ejemplo, si la palabra mal escrita es "haet", se debe sugerir
 * tanto "heat" como "hate".
 * <p>
 * Solo cambio de letras contiguas se considera como swap.
 * <p>
 * Estrategia generar y probar: para una palabra de n letras hay exactamente
 * n-1 swaps posibles, y cada candidato se valida con una consulta al
 * diccionario. Nunca se recorre el diccionario.
 */
public class SwapCorrector extends Corrector {

	private final Dictionary dict;

	/**
	 * Construcye el SwapCorrector usando un Dictionary.
	 *
	 * @param dict
	 * @throws IllegalArgumentException si el diccionario provisto es null
	 */
	public SwapCorrector(Dictionary dict) {
		if (dict == null) {
			throw new IllegalArgumentException("El diccionario no puede ser null");
		}
		this.dict = dict;
	}

	/**
	 *
	 * Este corrector sugiere correciones cuando dos letras adyacentes han sido cambiadas.
	 * <p>
	 * Un error comun es cambiar las letras de orden, e.g.
	 * "with" -> "wiht". Este corrector intenta dectectar palabras con exactamente un swap.
	 * <p>
	 * Por ejemplo, si la palabra mal escrita es "haet", se debe sugerir
	 * tanto "heat" como "hate".
	 * <p>
	 * Solo cambio de letras contiguas se considera como swap.
	 * <p>
	 * Ver superclase.
	 *
	 * @param wrong
	 * @return retorna un conjunto (potencialmente vacio) de sugerencias.
	 * @throws IllegalArgumentException si la entrada no es una palabra valida
	 */
	public Set<String> getCorrections(String wrong) {
		if (!TokenScanner.isWord(wrong)) {
			throw new IllegalArgumentException("No es una palabra valida: " + wrong);
		}
		String lower = wrong.toLowerCase(Locale.ROOT);
		Set<String> suggestions = new TreeSet<String>();
		char[] letters = lower.toCharArray();
		for (int i = 0; i + 1 < letters.length; i++) {
			swap(letters, i);
			String candidate = new String(letters);
			// Intercambiar dos letras iguales devuelve la misma palabra: no es
			// una edicion real y no se sugiere.
			if (!candidate.equals(lower) && dict.isWord(candidate)) {
				suggestions.add(candidate);
			}
			swap(letters, i);
		}
		return matchCase(wrong, suggestions);
	}

	private static void swap(char[] letters, int i) {
		char tmp = letters[i];
		letters[i] = letters[i + 1];
		letters[i + 1] = tmp;
	}
}
