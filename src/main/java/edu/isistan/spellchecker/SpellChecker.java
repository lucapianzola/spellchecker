package edu.isistan.spellchecker;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import edu.isistan.spellchecker.corrector.Corrector;
import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

/**
 * El SpellChecker usa un Dictionary, un Corrector, and I/O para chequear
 * de forma interactiva un stream de texto. Despues escribe la salida corregida
 * en un stream de salida. Los streams pueden ser archivos, sockets, o cualquier
 * otro stream de Java.
 * <p>
 * Nota:
 * <ul>
 * <li> La implementacion provista provee metodos utiles para implementar el SpellChecker.
 * <li> Toda la salida al usuario deben enviarse a System.out (salida estandar)
 * </ul>
 * <p>
 * El SpellChecker es usado por el SpellCkecherRunner. Ver:
 * @see SpellCheckerRunner
 */
public class SpellChecker {
	private Corrector corr;
	private Dictionary dict;

	/** Opcion del menu: dejar la palabra como esta. */
	private static final int IGNORE = 0;

	/** Opcion del menu: el usuario tipea el reemplazo. */
	private static final int TYPE_REPLACEMENT = 1;

	/** Las sugerencias del corrector arrancan en esta opcion. */
	private static final int FIRST_SUGGESTION = 2;

	/**
	 * Constructor del SpellChecker
	 * 
	 * @param c un Corrector
	 * @param d un Dictionary
	 */
	public SpellChecker(Corrector c, Dictionary d) {
		corr = c;
		dict = d;
	}

	/**
	 * Returna un entero desde el Scanner provisto. El entero estara en el rango [min, max].
	 * Si no se ingresa un entero o este esta fuera de rango, repreguntara.
	 *
	 * @param min
	 * @param max
	 * @param sc
	 */
	private int getNextInt(int min, int max, Scanner sc) {
		while (true) {
			try {
				int choice = Integer.parseInt(sc.next());
				if (choice >= min && choice <= max) {
					return choice;
				}
			} catch (NumberFormatException ex) {
				// Was not a number. Ignore and prompt again.
			}
			System.out.println("Entrada invalida. Pruebe de nuevo!");
		}
	}

	/**
	 * Retorna el siguiente String del Scanner.
	 *
	 * @param sc
	 */
	private String getNextString(Scanner sc) {
		return sc.next();
	}



	/**
	 * checkDocument interactivamente chequea un archivo de texto..  
	 * Internamente, debe usar un TokenScanner para parsear el documento.  
	 * Tokens de tipo palabra que no se encuentran en el diccionario deben ser corregidos
	 * ; otros tokens deben insertarse tal cual en en documento de salida.
	 * <p>
	 *
	 * @param in stream donde se encuentra el documento de entrada.
	 * @param input entrada interactiva del usuario. Por ejemplo, entrada estandar System.in
	 * @param out stream donde se escribe el documento de salida.
	 * @throws IOException si se produce algun error leyendo el documento.
	 */
	public void checkDocument(Reader in, InputStream input, Writer out) throws IOException {
		Scanner sc = new Scanner(input);

		TokenScanner tokens = new TokenScanner(in);
		while (tokens.hasNext()) {
			String token = tokens.next();

			// Los tokens no-palabra y las palabras conocidas pasan sin tocarse.
			// Asi se preservan espacios, saltos de linea y puntuacion del original.
			if (!TokenScanner.isWord(token) || dict.isWord(token)) {
				out.write(token);
				continue;
			}

			// Las sugerencias vienen de un TreeSet, o sea que su orden es
			// estable y alfabetico. Eso importa: el usuario elige por numero.
			List<String> suggestions = new ArrayList<String>(corr.getCorrections(token));
			printMenu(token, suggestions);

			int choice = getNextInt(IGNORE, TYPE_REPLACEMENT + suggestions.size(), sc);
			if (choice == IGNORE) {
				out.write(token);
			} else if (choice == TYPE_REPLACEMENT) {
				// El reemplazo del usuario se escribe tal cual lo tipeo, sin
				// pasarlo por matchCase.
				out.write(getNextString(sc));
			} else {
				out.write(suggestions.get(choice - FIRST_SUGGESTION));
			}
		}

		System.out.println();
		System.out.println("Document completed");
	}

	/**
	 * Muestra por salida estandar el menu de acciones para una palabra
	 * desconocida. El formato replica el de __gettysburgh_input_simulation.txt.
	 *
	 * @param word palabra que no esta en el diccionario
	 * @param suggestions sugerencias del corrector, en orden estable
	 */
	private void printMenu(String word, List<String> suggestions) {
		System.out.println();
		System.out.println("The word: \"" + word + "\" is not in the dictionary. Please enter the ");
		System.out.println("number corresponding with the appropriate action:");
		System.out.println(IGNORE + ": Ignore and continue");
		System.out.println(TYPE_REPLACEMENT + ": Replace with another word");
		for (int i = 0; i < suggestions.size(); i++) {
			System.out.println((FIRST_SUGGESTION + i) + ": Replace with \"" + suggestions.get(i) + "\"");
		}
	}
}
