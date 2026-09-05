package edu.isistan.spellchecker.corrector;

import java.io.*;
import java.util.Locale;

import edu.isistan.spellchecker.corrector.store.HashSetWordStore;
import edu.isistan.spellchecker.corrector.store.WordStore;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

/**
 * El diccionario maneja todas las palabras conocidas.
 * El diccionario es case insensitive
 *
 * Una palabra "valida" es una secuencia de letras (determinado por Character.isLetter)
 * o apostrofes.
 * <p>
 * El almacenamiento esta delegado en un {@link WordStore}. Eso permite cargar
 * el mismo diccionario en un HashSet, un TreeSet, un ArrayList ordenado o un
 * trie de prefijos y compararlos, sin cambiar ninguna de las firmas que usan
 * los tests provistos. Los constructores y metodos originales siguen intactos;
 * lo agregado es aditivo.
 */
public class Dictionary {

	private final WordStore store;

	/**
	 * Construye un diccionario usando un TokenScanner, con la estructura por
	 * defecto (tabla de hash).
	 * <p>
	 * Una palabra valida es una secuencia de letras (ver Character.isLetter) o apostrofes.
	 * Toda palabra no valida se debe ignorar
	 *
	 * @param ts
	 * @throws IOException Error leyendo el archivo
	 * @throws IllegalArgumentException el TokenScanner es null
	 */
	public Dictionary(TokenScanner ts) throws IOException {
		this(ts, new HashSetWordStore());
	}

	/**
	 * Construye un diccionario usando un TokenScanner y una estructura de
	 * almacenamiento concreta.
	 *
	 * @param ts fuente de palabras
	 * @param store estructura donde guardarlas
	 * @throws IOException Error leyendo el archivo
	 * @throws IllegalArgumentException si el TokenScanner o el WordStore son null
	 */
	public Dictionary(TokenScanner ts, WordStore store) throws IOException {
		if (ts == null) {
			throw new IllegalArgumentException("El TokenScanner no puede ser null");
		}
		if (store == null) {
			throw new IllegalArgumentException("El WordStore no puede ser null");
		}
		this.store = store;
		while (ts.hasNext()) {
			String token = ts.next();
			// Los tokens no-palabra (espacios, saltos de linea, numeros) se descartan.
			if (TokenScanner.isWord(token)) {
				store.add(normalize(token));
			}
		}
	}

	/**
	 * Construye un diccionario usando un archivo.
	 *
	 *
	 * @param filename
	 * @throws FileNotFoundException si el archivo no existe
	 * @throws IOException Error leyendo el archivo
	 */
	public static Dictionary make(String filename) throws IOException {
		Reader r = new FileReader(filename);
		Dictionary d = new Dictionary(new TokenScanner(r));
		r.close();
		return d;
	}

	/**
	 * Construye un diccionario usando un archivo y una estructura de
	 * almacenamiento concreta. Lo usan los benchmarks.
	 *
	 * @param filename
	 * @param store estructura donde guardar las palabras
	 * @throws IOException Error leyendo el archivo
	 */
	public static Dictionary make(String filename, WordStore store) throws IOException {
		Reader r = new FileReader(filename);
		try {
			return new Dictionary(new TokenScanner(r), store);
		} finally {
			r.close();
		}
	}

	/**
	 * Retorna el numero de palabras correctas en el diccionario.
	 * Recuerde que como es case insensitive si Dogs y doGs estan en el
	 * diccionario, cuentan como una sola palabra.
	 *
	 * @return numero de palabras unicas
	 */
	public int getNumWords() {
		return store.size();
	}

	/**
	 * Testea si una palabra es parte del diccionario. Si la palabra no esta en
	 * el diccionario debe retornar false. null debe retornar falso.
	 * Si en el diccionario esta la palabra Dog y se pregunta por la palabra dog
	 * debe retornar true, ya que es case insensitive.
	 *
	 * Llamar a este metodo no debe reabrir el archivo de palabras.
	 *
	 * @param word verifica si la palabra esta en el diccionario.
	 * Asuma que todos los espacios en blanco antes y despues de la palabra fueron removidos.
	 * @return si la palabra esta en el diccionario.
	 */
	public boolean isWord(String word) {
		if (!TokenScanner.isWord(word)) {
			return false;
		}
		return store.contains(normalize(word));
	}

	/**
	 * Normaliza una palabra para que el diccionario sea case insensitive.
	 * <p>
	 * Se usa Locale.ROOT y no el locale por defecto: en locale turco
	 * "I".toLowerCase() devuelve "i" sin punto, lo que cambiaria el conteo de
	 * palabras segun la maquina donde corra.
	 */
	private static String normalize(String word) {
		return word.toLowerCase(Locale.ROOT);
	}
}
