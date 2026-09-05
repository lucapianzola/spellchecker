package edu.isistan.spellchecker.benchmark;

import java.io.IOException;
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

/**
 * Compara el costo de una consulta al diccionario segun la estructura de datos
 * y el tamano del diccionario, separando busqueda exitosa de busqueda fallida.
 * <p>
 * La distincion importa: en un corrector ortografico la enorme mayoria de las
 * consultas son fallidas. SwapCorrector y Levenshtein generan candidatos y los
 * prueban, y casi todos los candidatos no son palabras.
 * <p>
 * JMH forkea una JVM por combinacion de benchmark y parametros, asi que cada
 * implementacion de WordStore se mide con un call site monomorfico. Medir las
 * cuatro en la misma JVM volveria megamorfica la llamada a contains y el JIT
 * dejaria de inlinearla, ensuciando todas las mediciones por igual.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Fork(2)
@Warmup(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
public class DictionaryLookupBenchmark {

	/** Cantidad de consultas distintas que se rotan. Potencia de dos. */
	private static final int PROBES = 1024;

	private static final int PROBE_MASK = PROBES - 1;

	/** Sufijo que no aparece en ninguna palabra del diccionario. */
	private static final String MISS_SUFFIX = "qzx";

	@Param({"smallDictionary.txt", "dictionary.txt"})
	public String dictionaryFile;

	@Param({"HASHSET", "TREESET", "ARRAYLIST", "TRIE"})
	public StoreKind store;

	private Dictionary dict;
	private String[] hits;
	private String[] misses;
	private int cursor;

	@Setup(Level.Trial)
	public void setUp() throws IOException {
		String[] words = DataFiles.readWords(dictionaryFile);
		dict = Dictionary.make(DataFiles.resolve(dictionaryFile), store.create());

		hits = new String[PROBES];
		misses = new String[PROBES];
		// Se recorre el archivo a saltos para no consultar siempre la misma
		// zona del diccionario y no favorecer a las estructuras ordenadas por
		// localidad de cache.
		int stride = Math.max(1, words.length / PROBES);
		for (int i = 0; i < PROBES; i++) {
			String word = words[(i * stride) % words.length];
			hits[i] = word;
			misses[i] = word + MISS_SUFFIX;
		}

		// Chequeo de cordura: si esto falla, el benchmark no mide lo que dice.
		if (!dict.isWord(hits[0]) || dict.isWord(misses[0])) {
			throw new IllegalStateException("Los conjuntos de consulta no son validos para "
					+ dictionaryFile);
		}
	}

	/** Busqueda exitosa: la palabra esta en el diccionario. */
	@Benchmark
	public void lookupHit(Blackhole bh) {
		bh.consume(dict.isWord(hits[cursor++ & PROBE_MASK]));
	}

	/** Busqueda fallida: el caso dominante en un corrector ortografico. */
	@Benchmark
	public void lookupMiss(Blackhole bh) {
		bh.consume(dict.isWord(misses[cursor++ & PROBE_MASK]));
	}
}
