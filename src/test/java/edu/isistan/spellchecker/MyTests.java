package edu.isistan.spellchecker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.TreeSet;

import org.junit.Test;

import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.corrector.impl.FileCorrector;
import edu.isistan.spellchecker.corrector.impl.Levenshtein;
import edu.isistan.spellchecker.corrector.impl.SwapCorrector;
import edu.isistan.spellchecker.corrector.store.ArrayListWordStore;
import edu.isistan.spellchecker.corrector.store.HashSetWordStore;
import edu.isistan.spellchecker.corrector.store.TreeSetWordStore;
import edu.isistan.spellchecker.corrector.store.TrieWordStore;
import edu.isistan.spellchecker.corrector.store.WordStore;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

/**
 * Tests propios. Cubre los casos pedidos por el enunciado para TokenScanner,
 * Dictionary, FileCorrector y SwapCorrector, mas la comparacion entre las
 * distintas implementaciones de WordStore.
 */
public class MyTests {

	private static final String SMALL_DICTIONARY = "smallDictionary.txt";

	/** Cantidad de palabras unicas case-insensitive en smallDictionary.txt. */
	private static final int SMALL_DICTIONARY_WORDS = 32;

	// ------------------------------------------------------------------
	// Helpers
	// ------------------------------------------------------------------

	private Set<String> makeSet(String[] strings) {
		Set<String> mySet = new TreeSet<String>();
		for (String s : strings) {
			mySet.add(s);
		}
		return mySet;
	}

	/** Consume un TokenScanner completo y devuelve la lista de tokens. */
	private List<String> tokenize(String input) throws IOException {
		Reader reader = new StringReader(input);
		try {
			TokenScanner scanner = new TokenScanner(reader);
			List<String> tokens = new ArrayList<String>();
			while (scanner.hasNext()) {
				tokens.add(scanner.next());
			}
			return tokens;
		} finally {
			reader.close();
		}
	}

	private Dictionary smallDictionary() throws IOException {
		return smallDictionary(new HashSetWordStore());
	}

	private Dictionary smallDictionary(WordStore store) throws IOException {
		Reader reader = new FileReader(SMALL_DICTIONARY);
		try {
			return new Dictionary(new TokenScanner(reader), store);
		} finally {
			reader.close();
		}
	}

	// ==================================================================
	// TokenScanner
	// ==================================================================

	/** La entrada es vacia. */
	@Test public void testTokenScannerEmptyInput() throws IOException {
		assertEquals("sin tokens", new ArrayList<String>(), tokenize(""));
	}

	/** La entrada es vacia: next() debe fallar. */
	@Test public void testTokenScannerEmptyInputNextThrows() throws IOException {
		Reader reader = new StringReader("");
		try {
			TokenScanner scanner = new TokenScanner(reader);
			assertFalse("no debe haber tokens", scanner.hasNext());
			scanner.next();
			fail("Se esperaba NoSuchElementException al final del stream");
		} catch (NoSuchElementException e) {
			// Esperado.
		} finally {
			reader.close();
		}
	}

	/** La entrada tiene un solo token palabra. */
	@Test public void testTokenScannerSingleWordToken() throws IOException {
		assertEquals(Arrays.asList("arent"), tokenize("arent"));
	}

	/** La entrada tiene un solo token no-palabra. */
	@Test public void testTokenScannerSingleNonWordToken() throws IOException {
		assertEquals(Arrays.asList(" 123 !\n"), tokenize(" 123 !\n"));
	}

	/** La entrada tiene los dos tipos de tokens y termina en token palabra. */
	@Test public void testTokenScannerEndsWithWordToken() throws IOException {
		assertEquals(Arrays.asList("It's", " 2 ", "e", "-", "mail"),
				tokenize("It's 2 e-mail"));
	}

	/** La entrada tiene los dos tipos de tokens y termina en token no-palabra. */
	@Test public void testTokenScannerEndsWithNonWordToken() throws IOException {
		assertEquals(Arrays.asList("They", " ", "aren't", " ", "brown", ", ", "are",
				" ", "they", "?"), tokenize("They aren't brown, are they?"));
	}

	/** Distintos saltos de linea quedan dentro del mismo token no-palabra. */
	@Test public void testTokenScannerLineBreaks() throws IOException {
		assertEquals(Arrays.asList("a", "\r\n", "b", "\n", "c"), tokenize("a\r\nb\nc"));
	}

	/** La concatenacion de los tokens reconstruye la entrada original. */
	@Test public void testTokenScannerPreservesInput() throws IOException {
		String input = "    Fuor score,\n\n  and seven years ago!  ";
		StringBuilder rebuilt = new StringBuilder();
		for (String token : tokenize(input)) {
			rebuilt.append(token);
		}
		assertEquals(input, rebuilt.toString());
	}

	@Test public void testTokenScannerNullReader() throws IOException {
		try {
			new TokenScanner(null);
			fail("Se esperaba IllegalArgumentException con un Reader null");
		} catch (IllegalArgumentException e) {
			// Esperado.
		}
	}

	// ==================================================================
	// Dictionary
	// ==================================================================

	/** Chequear por una palabra que esta en el diccionario. */
	@Test(timeout = 500) public void testDictionaryWordPresent() throws IOException {
		Dictionary d = smallDictionary();
		assertTrue("apple esta en el archivo", d.isWord("apple"));
		assertTrue("it's esta en el archivo", d.isWord("it's"));
	}

	/** Chequear por una palabra que NO esta en el diccionario. */
	@Test(timeout = 500) public void testDictionaryWordAbsent() throws IOException {
		Dictionary d = smallDictionary();
		assertFalse("pineapple no esta en el archivo", d.isWord("pineapple"));
		assertFalse("appl no esta en el archivo", d.isWord("appl"));
	}

	/** Preguntar por el numero de palabras en el diccionario. */
	@Test(timeout = 500) public void testDictionaryNumWords() throws IOException {
		// his aparece dos veces y Any/any difieren solo en capitalizacion:
		// las tres colapsan en el conteo case insensitive.
		assertEquals(SMALL_DICTIONARY_WORDS, smallDictionary().getNumWords());
	}

	/** Verificar que el String vacio no sea una palabra. */
	@Test(timeout = 500) public void testDictionaryEmptyStringIsNotAWord() throws IOException {
		assertFalse("el string vacio no es una palabra", smallDictionary().isWord(""));
	}

	/** null tampoco es una palabra. */
	@Test(timeout = 500) public void testDictionaryNullIsNotAWord() throws IOException {
		assertFalse("null no es una palabra", smallDictionary().isWord(null));
	}

	/** Una secuencia con caracteres no validos no es una palabra. */
	@Test(timeout = 500) public void testDictionaryInvalidWord() throws IOException {
		Dictionary d = smallDictionary();
		assertFalse("a1 no es una palabra valida", d.isWord("a1"));
		assertFalse("espacio + apple no es una palabra valida", d.isWord(" apple"));
	}

	/** La misma palabra con distintas capitalizaciones esta en el diccionario. */
	@Test(timeout = 500) public void testDictionaryIsCaseInsensitive() throws IOException {
		Dictionary d = smallDictionary();
		String[] variants = new String[]{"yours", "Yours", "YOURS", "yOuRs", "yourS"};
		for (String variant : variants) {
			assertTrue(variant + " deberia estar en el diccionario", d.isWord(variant));
		}
		// Yours esta con mayuscula en el archivo y you con minuscula:
		// ambos se resuelven igual en las dos direcciones.
		assertTrue("YOU deberia estar en el diccionario", d.isWord("YOU"));
	}

	@Test(timeout = 500) public void testDictionaryNullStoreRejected() throws IOException {
		Reader reader = new FileReader(SMALL_DICTIONARY);
		try {
			new Dictionary(new TokenScanner(reader), null);
			fail("Se esperaba IllegalArgumentException con un WordStore null");
		} catch (IllegalArgumentException e) {
			// Esperado.
		} finally {
			reader.close();
		}
	}

	// ==================================================================
	// Dictionary: comparacion entre estructuras de datos
	// ==================================================================

	/**
	 * Las cuatro implementaciones de WordStore tienen que ser indistinguibles
	 * desde afuera. Es el test que respalda la comparacion del informe: si el
	 * trie no da lo mismo que el HashSet, los benchmarks no comparan nada.
	 */
	@Test(timeout = 2000) public void testAllWordStoresAgree() throws IOException {
		WordStore[] stores = new WordStore[]{
				new HashSetWordStore(),
				new TreeSetWordStore(),
				new ArrayListWordStore(),
				new TrieWordStore()};

		String[] probes = new String[]{"apple", "Banana", "it's", "YOURS", "any", "his",
				"pineapple", "appl", "applee", "", "zzz", "a", "i"};

		Dictionary reference = smallDictionary(new HashSetWordStore());
		for (WordStore store : stores) {
			Dictionary d = smallDictionary(store);
			assertEquals(store.describe() + ": misma cantidad de palabras",
					reference.getNumWords(), d.getNumWords());
			for (String probe : probes) {
				assertEquals(store.describe() + ": isWord(" + probe + ")",
						reference.isWord(probe), d.isWord(probe));
			}
		}
	}

	/**
	 * La consulta por prefijo es lo que el trie hace y las estructuras basadas
	 * en Set no: es la justificacion de la estructura en el informe.
	 */
	@Test(timeout = 2000) public void testTriePrefixQueries() throws IOException {
		TrieWordStore trie = new TrieWordStore();
		Dictionary d = smallDictionary(trie);

		assertTrue("ban es prefijo de banana", trie.hasPrefix("ban"));
		assertTrue("it es prefijo de its", trie.hasPrefix("it"));
		assertTrue("una palabra completa tambien es prefijo", trie.hasPrefix("apple"));
		assertFalse("zx no es prefijo de nada", trie.hasPrefix("zx"));
		assertFalse("applf no es prefijo de nada", trie.hasPrefix("applf"));

		// Ser prefijo no implica ser palabra.
		assertTrue(trie.hasPrefix("bana"));
		assertFalse(d.isWord("bana"));

		assertTrue("el trie tiene nodos", trie.countNodes() > 0);
	}

	// ==================================================================
	// FileCorrector
	// ==================================================================

	/**
	 * Archivo con espacios extras alrededor de las lineas y de las comas.
	 * Usa spacesMisspellings.txt, creado para este test.
	 */
	@Test public void testFileCorrectorIgnoresSurroundingSpaces()
			throws IOException, FileCorrector.FormatException {
		FileCorrector c = FileCorrector.make("spacesMisspellings.txt");
		assertEquals("los espacios alrededor se ignoran",
				makeSet(new String[]{"lion"}), c.getCorrections("lyon"));
		// Los espacios internos de la sugerencia si se conservan.
		assertEquals("los espacios internos se conservan",
				makeSet(new String[]{"in spite"}), c.getCorrections("inspite"));
	}

	/** Pedir correcciones para una palabra sin correcciones. */
	@Test public void testFileCorrectorWordWithoutCorrections()
			throws IOException, FileCorrector.FormatException {
		FileCorrector c = FileCorrector.make("spacesMisspellings.txt");
		assertEquals("sin entrada en el archivo, set vacio",
				new TreeSet<String>(), c.getCorrections("elefante"));
	}

	/** Pedir correcciones para una palabra con multiples correcciones. */
	@Test public void testFileCorrectorWordWithMultipleCorrections()
			throws IOException, FileCorrector.FormatException {
		FileCorrector c = FileCorrector.make("spacesMisspellings.txt");
		assertEquals("palabar tiene dos correcciones",
				makeSet(new String[]{"palabra", "palabras"}), c.getCorrections("palabar"));
	}

	/** Correcciones para palabras con distintas capitalizaciones. */
	@Test public void testFileCorrectorIsCaseInsensitive()
			throws IOException, FileCorrector.FormatException {
		FileCorrector c = FileCorrector.make("spacesMisspellings.txt");
		Set<String> lower = makeSet(new String[]{"palabra", "palabras"});
		Set<String> capitalized = makeSet(new String[]{"Palabra", "Palabras"});

		assertEquals("palabar", lower, c.getCorrections("palabar"));
		assertEquals("palABAR", lower, c.getCorrections("palABAR"));
		assertEquals("PaLaBar", capitalized, c.getCorrections("PaLaBar"));
		assertEquals("PALABAR", capitalized, c.getCorrections("PALABAR"));

		// La clave del archivo esta en mayusculas y se encuentra igual.
		assertEquals("TIGGER en el archivo, tigger en la consulta",
				makeSet(new String[]{"tiger"}), c.getCorrections("tigger"));
	}

	@Test public void testFileCorrectorFormatErrors() throws IOException {
		String[] badLines = new String[]{",correct", "wrong,", "wrong correct",
				"wrong,correct,", "  ,  correct  ", "wrong,,correct"};
		for (String bad : badLines) {
			try {
				new FileCorrector(new StringReader(bad));
				fail("Se esperaba FormatException para: [" + bad + "]");
			} catch (FileCorrector.FormatException e) {
				// Esperado.
			}
		}
	}

	@Test public void testFileCorrectorBlankLinesAreIgnored()
			throws IOException, FileCorrector.FormatException {
		FileCorrector c = new FileCorrector(new StringReader("\n\nlyon,lion\n\n"));
		assertEquals(makeSet(new String[]{"lion"}), c.getCorrections("lyon"));
	}

	@Test public void testFileCorrectorRejectsInvalidWord()
			throws IOException, FileCorrector.FormatException {
		FileCorrector c = FileCorrector.make("smallMisspellings.txt");
		try {
			c.getCorrections("");
			fail("Se esperaba IllegalArgumentException con el string vacio");
		} catch (IllegalArgumentException e) {
			// Esperado.
		}
	}

	// ==================================================================
	// SwapCorrector
	// ==================================================================

	/** Proveer un diccionario null. */
	@Test public void testSwapCorrectorNullDictionary() {
		try {
			new SwapCorrector(null);
			fail("Se esperaba IllegalArgumentException con un diccionario null");
		} catch (IllegalArgumentException e) {
			// Esperado.
		}
	}

	/**
	 * Pedir correcciones para una palabra que esta en el diccionario.
	 * <p>
	 * Se usa un diccionario armado a mano donde form y from estan las dos:
	 * asi la palabra consultada es valida y aun asi tiene una sugerencia.
	 */
	@Test public void testSwapCorrectorWordInDictionary() throws IOException {
		Dictionary d = new Dictionary(new TokenScanner(new StringReader("form from")));
		SwapCorrector swap = new SwapCorrector(d);
		assertTrue("form esta en el diccionario", d.isWord("form"));
		assertEquals("form -> {from}", makeSet(new String[]{"from"}), swap.getCorrections("form"));
	}

	/**
	 * Una palabra con dos letras adyacentes iguales no se sugiere a si misma:
	 * intercambiarlas devuelve la misma palabra y eso no es una edicion.
	 */
	@Test public void testSwapCorrectorDoesNotSuggestItself() throws IOException {
		Dictionary d = new Dictionary(new TokenScanner(new StringReader("book")));
		SwapCorrector swap = new SwapCorrector(d);
		assertEquals("book -> {}", new TreeSet<String>(), swap.getCorrections("book"));
	}

	/** Pedir correcciones para una palabra con distintas capitalizaciones. */
	@Test public void testSwapCorrectorIsCaseInsensitive() throws IOException {
		SwapCorrector swap = new SwapCorrector(smallDictionary());
		assertEquals("cya -> {cay}", makeSet(new String[]{"cay"}), swap.getCorrections("cya"));
		assertEquals("cYa -> {cay}", makeSet(new String[]{"cay"}), swap.getCorrections("cYa"));
		assertEquals("Cya -> {Cay}", makeSet(new String[]{"Cay"}), swap.getCorrections("Cya"));
		assertEquals("CYA -> {Cay}", makeSet(new String[]{"Cay"}), swap.getCorrections("CYA"));
	}

	@Test public void testSwapCorrectorRejectsInvalidWord() throws IOException {
		SwapCorrector swap = new SwapCorrector(smallDictionary());
		try {
			swap.getCorrections(null);
			fail("Se esperaba IllegalArgumentException con null");
		} catch (IllegalArgumentException e) {
			// Esperado.
		}
	}

	// ==================================================================
	// Levenshtein
	// ==================================================================

	/** Una palabra sin vecinos a distancia uno no tiene sugerencias. */
	@Test public void testLevenshteinWithoutNeighbours() throws IOException {
		Levenshtein lev = new Levenshtein(smallDictionary());
		assertEquals("zzzz -> {}", new TreeSet<String>(), lev.getCorrections("zzzz"));
	}

	/**
	 * El apostrofe no es una letra para Levenshtein: aunque it's esta en el
	 * diccionario, no se sugiere como insercion sobre its.
	 */
	@Test public void testLevenshteinIgnoresApostrophe() throws IOException {
		Dictionary d = smallDictionary();
		Levenshtein lev = new Levenshtein(d);
		assertTrue("it's esta en el diccionario", d.isWord("it's"));
		assertFalse("it's no se sugiere: el apostrofe no es una edicion",
				lev.getCorrections("its").contains("it's"));
	}

	/** Sustituir una letra por si misma no cuenta como edicion. */
	@Test public void testLevenshteinSubstitutionSkipsIdentity() throws IOException {
		Levenshtein lev = new Levenshtein(smallDictionary());
		assertFalse("teh no se sugiere a si mismo",
				lev.getSubstitutions("teh").contains("teh"));
	}

	@Test public void testLevenshteinRejectsInvalidWord() throws IOException {
		Levenshtein lev = new Levenshtein(smallDictionary());
		try {
			lev.getCorrections("a1");
			fail("Se esperaba IllegalArgumentException con a1");
		} catch (IllegalArgumentException e) {
			// Esperado.
		}
	}
}
