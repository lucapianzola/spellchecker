package edu.isistan.spellchecker.corrector.impl;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import edu.isistan.spellchecker.corrector.Corrector;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

import java.io.*;

/**
 * Corrector basado en un archivo.
 * <p>
 * Las correcciones se guardan en un HashMap de palabra mal escrita a conjunto
 * de sugerencias. La clave se normaliza a minusculas, lo que hace la busqueda
 * case insensitive en O(1) sin recorrer nada. El valor es un TreeSet para que
 * las sugerencias salgan siempre en el mismo orden, cosa que importa porque el
 * SpellChecker las numera en un menu.
 */
public class FileCorrector extends Corrector {

	/** Clase especial que se utiliza al tener
	 * algun error de formato en el archivo de entrada.
	 */
	public static class FormatException extends Exception {

		private static final long serialVersionUID = 1L;

		public FormatException(String msg) {
			super(msg);
		}
	}

	private final Map<String, Set<String>> corrections = new HashMap<String, Set<String>>();

	/**
	 * Constructor del FileReader
	 *
	 * Utilice un BufferedReader para leer el archivo de definicion
	 *
	 * <p>
	 * Cada linea del archivo del diccionario tiene el siguiente formato:
	 * misspelled_word,corrected_version
	 *
	 * <p>
	 *Ejemplo:<br>
	 * <pre>
	 * aligatur,alligator<br>
	 * baloon,balloon<br>
	 * inspite,in spite<br>
	 * who'ev,who've<br>
	 * ther,their<br>
	 * ther,there<br>
	 * </pre>
	 * <p>
	 * Estas lineas no son case-insensitive, por lo que todas deberian generar el mismo efecto:<br>
	 * <pre>
	 * baloon,balloon<br>
	 * Baloon,balloon<br>
	 * Baloon,Balloon<br>
	 * BALOON,balloon<br>
	 * bAlOon,BALLOON<br>
	 * </pre>
	 * <p>
	 * Debe ignorar todos los espacios vacios alrededor de las palabras, por lo
	 * que estas entradas son todas equivalentes:<br>
	 * <pre>
	 * inspite,in spite<br>
	 *    inspite,in spite<br>
	 * inspite   ,in spite<br>
	 *  inspite ,   in spite  <br>
	 * </pre>
	 * Los espacios son permitidos dentro de las sugerencias.
	 *
	 * <p>
	 * Deberia arrojar <code>FileCorrector.FormatException</code> si se encuentra algun
	 * error de formato:<br>
	 * <pre>
	 * ,correct<br>
	 * wrong,<br>
	 * wrong correct<br>
	 * wrong,correct,<br>
	 * </pre>
	 * <p>
	 *
	 * @param r Secuencia de caracteres
	 * @throws IOException error leyendo el archivo
	 * @throws FileCorrector.FormatException error de formato
	 * @throws IllegalArgumentException reader es null
	 */
	public FileCorrector(Reader r) throws IOException, FormatException {
		if (r == null) {
			throw new IllegalArgumentException("El Reader no puede ser null");
		}
		BufferedReader reader = (r instanceof BufferedReader)
				? (BufferedReader) r
				: new BufferedReader(r);

		String line;
		int lineNumber = 0;
		while ((line = reader.readLine()) != null) {
			lineNumber++;
			String trimmed = line.trim();
			// Una linea en blanco no es un error de formato, simplemente no aporta nada.
			if (trimmed.isEmpty()) {
				continue;
			}
			int comma = trimmed.indexOf(',');
			if (comma < 0) {
				throw new FormatException("Linea " + lineNumber + ": falta la coma -> " + line);
			}
			if (trimmed.indexOf(',', comma + 1) >= 0) {
				throw new FormatException("Linea " + lineNumber + ": mas de una coma -> " + line);
			}
			String wrong = trimmed.substring(0, comma).trim();
			String suggestion = trimmed.substring(comma + 1).trim();
			if (wrong.isEmpty()) {
				throw new FormatException("Linea " + lineNumber + ": palabra vacia -> " + line);
			}
			if (suggestion.isEmpty()) {
				throw new FormatException("Linea " + lineNumber + ": correccion vacia -> " + line);
			}
			addCorrection(wrong, suggestion);
		}
	}

	/** Construye el Filereader.
	 *
	 * @param filename
	 * @throws IOException
	 * @throws FileCorrector.FormatException
	 * @throws FileNotFoundException
	 */
	public static FileCorrector make(String filename) throws IOException, FormatException {
		Reader r = new FileReader(filename);
		FileCorrector fc;
		try {
			fc = new FileCorrector(r);
		} finally {
			if (r != null) { r.close(); }
		}
		return fc;
	}

	/**
	 * Retorna una lista de correcciones para una palabra dada.
	 * Si la palabra mal escrita no esta en el diccionario el set es vacio.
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
		Set<String> suggestions = corrections.get(normalize(wrong));
		if (suggestions == null) {
			return new TreeSet<String>();
		}
		return matchCase(wrong, suggestions);
	}

	private void addCorrection(String wrong, String suggestion) {
		String key = normalize(wrong);
		Set<String> suggestions = corrections.get(key);
		if (suggestions == null) {
			suggestions = new TreeSet<String>();
			corrections.put(key, suggestions);
		}
		// Se guarda normalizada: matchCase reaplica la capitalizacion despues.
		suggestions.add(normalize(suggestion));
	}

	private static String normalize(String s) {
		return s.toLowerCase(Locale.ROOT);
	}
}
