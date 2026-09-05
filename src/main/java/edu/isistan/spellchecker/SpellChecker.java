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

public class SpellChecker {
	private Corrector corr;
	private Dictionary dict;

	private static final int IGNORE = 0;

	private static final int TYPE_REPLACEMENT = 1;

	private static final int FIRST_SUGGESTION = 2;

	public SpellChecker(Corrector c, Dictionary d) {
		corr = c;
		dict = d;
	}

	private int getNextInt(int min, int max, Scanner sc) {
		while (true) {
			try {
				int choice = Integer.parseInt(sc.next());
				if (choice >= min && choice <= max) {
					return choice;
				}
			} catch (NumberFormatException ex) {
			}
			System.out.println("Entrada invalida. Pruebe de nuevo!");
		}
	}

	private String getNextString(Scanner sc) {
		return sc.next();
	}

	public void checkDocument(Reader in, InputStream input, Writer out) throws IOException {
		Scanner sc = new Scanner(input);

		TokenScanner tokens = new TokenScanner(in);
		while (tokens.hasNext()) {
			String token = tokens.next();

			if (!TokenScanner.isWord(token) || dict.isWord(token)) {
				out.write(token);
				continue;
			}

			List<String> suggestions = new ArrayList<String>(corr.getCorrections(token));
			printMenu(token, suggestions);

			int choice = getNextInt(IGNORE, TYPE_REPLACEMENT + suggestions.size(), sc);
			if (choice == IGNORE) {
				out.write(token);
			} else if (choice == TYPE_REPLACEMENT) {
				out.write(getNextString(sc));
			} else {
				out.write(suggestions.get(choice - FIRST_SUGGESTION));
			}
		}

		System.out.println();
		System.out.println("Document completed");
	}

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
