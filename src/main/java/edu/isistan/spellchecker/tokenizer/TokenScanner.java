package edu.isistan.spellchecker.tokenizer;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Dado un archivo provee un metodo para recorrerlo.
 * <p>
 * El recorrido devuelve tokens maximales que alternan entre token palabra
 * (secuencia de caracteres validos) y token no-palabra (todo lo demas,
 * incluidos espacios y saltos de linea). No se descarta ningun caracter: la
 * concatenacion de todos los tokens reconstruye la entrada exacta, lo que
 * permite al SpellChecker preservar el formato del documento original.
 */
public class TokenScanner implements Iterator<String> {

	/** Valor que devuelve Reader.read() al llegar al fin del stream. */
	private static final int END_OF_STREAM = -1;

	/** Tamano del buffer de lectura, en caracteres. */
	private static final int BUFFER_SIZE = 8192;

	private final Reader in;

	/** Buffer propio: ver la nota de rendimiento del constructor. */
	private final char[] buffer = new char[BUFFER_SIZE];

	private int bufferPos;
	private int bufferLimit;
	private boolean exhausted;

	/**
	 * Se reusa entre tokens en vez de crear un StringBuilder por token. El
	 * diccionario grande genera unos 125 mil tokens; reusarlo evita otras
	 * tantas asignaciones.
	 */
	private final StringBuilder token = new StringBuilder();

	/** Proximo caracter a consumir, o END_OF_STREAM. */
	private int lookahead;

	/**
	 * Crea un TokenScanner.
	 * <p>
	 * Como un iterador, el TokenScanner solo debe leer lo justo y
	 * necesario para implementar los metodos next() y hasNext().
	 * No se debe leer toda la entrada de una.
	 * <p>
	 * Nota de rendimiento: el scanner mantiene su propio buffer de caracteres
	 * y llena de a 8 KB con read(char[], int, int), en vez de llamar a read()
	 * por caracter. El diccionario grande son 553 mil caracteres, y una
	 * llamada por caracter atraviesa el StreamDecoder sincronizado del
	 * FileReader cada vez. Con lectura en bloque el test de Gettysburg, que
	 * tiene un timeout de 500 ms e incluye cargar el diccionario completo,
	 * entra con margen.
	 *
	 * @param in fuente de entrada
	 * @throws IOException si hay algun error leyendo.
	 * @throws IllegalArgumentException si el Reader provisto es null
	 */
	public TokenScanner(java.io.Reader in) throws IOException {
		if (in == null) {
			throw new IllegalArgumentException("El Reader no puede ser null");
		}
		this.in = in;
		this.lookahead = readChar();
	}

	/**
	 * Determina si un caracter es una caracter valido para una palabra.
	 * <p>
	 * Un caracter valido es una letra (
	 * Character.isLetter) o una apostrofe '\''.
	 *
	 * @param c
	 * @return true si es un caracter
	 */
	public static boolean isWordCharacter(int c) {
		return c != END_OF_STREAM && (Character.isLetter(c) || c == '\'');
	}

	/**
	 * Determina si un string es una palabra valida.
	 * Null no es una palabra valida.
	 * Un string que todos sus caracteres son validos es una palabra.
	 * <p>
	 * El string vacio NO es una palabra valida. El javadoc original de la
	 * catedra dice lo contrario, pero TokenScannerTest.testIsWord assertea
	 * assertFalse(TokenScanner.isWord("")), y los tests no se modifican.
	 *
	 * @param s
	 * @return true si el string es una palabra.
	 */
	public static boolean isWord(String s) {
		if (s == null || s.isEmpty()) {
			return false;
		}
		for (int i = 0; i < s.length(); i++) {
			if (!isWordCharacter(s.charAt(i))) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Determina si hay otro token en el reader.
	 */
	public boolean hasNext() {
		return lookahead != END_OF_STREAM;
	}

	/**
	 * Retorna el siguiente token.
	 * <p>
	 * Acumula en un StringBuilder mientras la clase del caracter (palabra o
	 * no-palabra) no cambie. Concatenar Strings aca seria cuadratico sobre los
	 * 553 mil caracteres del diccionario grande.
	 *
	 * @throws NoSuchElementException cuando se alcanzo el final de stream
	 */
	public String next() {
		if (!hasNext()) {
			throw new NoSuchElementException("No hay mas tokens");
		}
		final boolean wordToken = isWordCharacter(lookahead);
		token.setLength(0);
		while (lookahead != END_OF_STREAM && isWordCharacter(lookahead) == wordToken) {
			token.append((char) lookahead);
			advance();
		}
		return token.toString();
	}

	/**
	 * Iterator.remove() no tiene sentido sobre un stream de solo lectura.
	 */
	public void remove() {
		throw new UnsupportedOperationException("TokenScanner es de solo lectura");
	}

	/**
	 * Avanza el lookahead un caracter.
	 * <p>
	 * Iterator.next() no declara IOException, asi que un error de lectura a
	 * mitad del recorrido se propaga envuelto en UncheckedIOException.
	 */
	private void advance() {
		try {
			lookahead = readChar();
		} catch (IOException e) {
			throw new UncheckedIOException("Error leyendo el stream de entrada", e);
		}
	}

	/**
	 * Devuelve el siguiente caracter del buffer, rellenandolo si hace falta.
	 *
	 * @return el caracter, o END_OF_STREAM si no queda nada
	 */
	private int readChar() throws IOException {
		while (bufferPos >= bufferLimit) {
			if (exhausted) {
				return END_OF_STREAM;
			}
			bufferLimit = in.read(buffer, 0, buffer.length);
			bufferPos = 0;
			if (bufferLimit < 0) {
				exhausted = true;
				bufferLimit = 0;
				return END_OF_STREAM;
			}
		}
		return buffer[bufferPos++];
	}
}
