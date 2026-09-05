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

import edu.isistan.spellchecker.corrector.store.WordStore;

/**
 * Mide el costo de construir el diccionario con cada estructura.
 * <p>
 * Las palabras se leen del disco una sola vez en el setup y quedan en un
 * arreglo. El metodo medido solo puebla la estructura, para que el numero sea
 * el costo de la estructura y no el del I/O ni el del tokenizador.
 * <p>
 * Se llama a size() al final para forzar la compactacion perezosa del
 * ArrayList ordenado: sin eso el benchmark le atribuiria un costo de carga
 * artificialmente bajo, porque el ordenamiento quedaria pendiente.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Fork(2)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
public class DictionaryBuildBenchmark {

	@Param({"smallDictionary.txt", "dictionary.txt"})
	public String dictionaryFile;

	@Param({"HASHSET", "TREESET", "ARRAYLIST", "TRIE"})
	public StoreKind store;

	private String[] words;

	@Setup(Level.Trial)
	public void setUp() throws IOException {
		words = DataFiles.readWords(dictionaryFile);
	}

	@Benchmark
	public void build(Blackhole bh) {
		WordStore target = store.create();
		for (int i = 0; i < words.length; i++) {
			target.add(words[i]);
		}
		bh.consume(target.size());
	}
}
