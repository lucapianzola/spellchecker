package edu.isistan.spellchecker.benchmark;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.corrector.impl.Levenshtein;
import edu.isistan.spellchecker.corrector.impl.SwapCorrector;
import edu.isistan.spellchecker.tokenizer.TokenScanner;

/**
 * Compara el costo de sugerir correcciones con SwapCorrector y con
 * Levenshtein, sobre el diccionario completo.
 * <p>
 * Es la traduccion practica de la diferencia teorica: SwapCorrector hace n-1
 * consultas por palabra y Levenshtein hace del orden de 52n. Como ambos usan
 * la misma estructura subyacente, el cociente entre los dos tiempos deberia
 * acercarse a esa relacion.
 * <p>
 * Las palabras mal escritas salen de misspellings.txt, que son errores reales
 * y no cadenas al azar.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Fork(2)
@Warmup(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
public class CorrectorBenchmark {

	private static final int PROBES = 512;

	private static final int PROBE_MASK = PROBES - 1;

	private static final String MISSPELLINGS = "misspellings.txt";

	@Param({"dictionary.txt"})
	public String dictionaryFile;

	@Param({"HASHSET", "TRIE"})
	public StoreKind store;

	private SwapCorrector swap;
	private Levenshtein levenshtein;
	private String[] wrongWords;
	private int cursor;

	@Setup(Level.Trial)
	public void setUp() throws IOException {
		Dictionary dict = Dictionary.make(DataFiles.resolve(dictionaryFile), store.create());
		swap = new SwapCorrector(dict);
		levenshtein = new Levenshtein(dict);
		wrongWords = loadMisspelledWords();
	}

	/** Sugerencias por swap de letras adyacentes: n-1 consultas. */
	@Benchmark
	public void swapCorrections(Blackhole bh) {
		bh.consume(swap.getCorrections(wrongWords[cursor++ & PROBE_MASK]));
	}

	/** Sugerencias a edit distance uno: del orden de 52n consultas. */
	@Benchmark
	public void levenshteinCorrections(Blackhole bh) {
		bh.consume(levenshtein.getCorrections(wrongWords[cursor++ & PROBE_MASK]));
	}

	/**
	 * Toma las palabras mal escritas de la columna izquierda de
	 * misspellings.txt, descartando las que no son palabras validas.
	 */
	private String[] loadMisspelledWords() throws IOException {
		List<String> collected = new ArrayList<String>();
		BufferedReader reader = new BufferedReader(new FileReader(DataFiles.resolve(MISSPELLINGS)));
		try {
			String line;
			while ((line = reader.readLine()) != null && collected.size() < PROBES) {
				int comma = line.indexOf(',');
				if (comma <= 0) {
					continue;
				}
				String wrong = line.substring(0, comma).trim().toLowerCase(Locale.ROOT);
				if (TokenScanner.isWord(wrong)) {
					collected.add(wrong);
				}
			}
		} finally {
			reader.close();
		}
		if (collected.isEmpty()) {
			throw new IllegalStateException("No se pudo leer ninguna palabra de " + MISSPELLINGS);
		}
		// Se completa hasta PROBES repitiendo, para poder usar la mascara.
		String[] probes = new String[PROBES];
		for (int i = 0; i < PROBES; i++) {
			probes[i] = collected.get(i % collected.size());
		}
		return probes;
	}
}
