package edu.isistan.spellchecker.benchmark;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
import edu.isistan.spellchecker.corrector.store.TrieWordStore;

@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Fork(2)
@Warmup(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
public class TriePrefixBenchmark {

	private static final int PROBES = 256;

	private static final int PROBE_MASK = PROBES - 1;

	private static final int PREFIX_LENGTH = 4;

	@Param({"dictionary.txt"})
	public String dictionaryFile;

	private TrieWordStore trie;
	private String[] words;
	private String[] existingPrefixes;
	private String[] missingPrefixes;
	private int cursor;

	@Setup(Level.Trial)
	public void setUp() throws IOException {
		words = DataFiles.readWords(dictionaryFile);
		trie = new TrieWordStore();
		Dictionary.make(DataFiles.resolve(dictionaryFile), trie);

		List<String> sampled = new ArrayList<String>();
		int stride = Math.max(1, words.length / PROBES);
		for (int i = 0; i < words.length; i += stride) {
			if (words[i].length() >= PREFIX_LENGTH) {
				sampled.add(words[i].substring(0, PREFIX_LENGTH));
			}
		}
		if (sampled.isEmpty()) {
			throw new IllegalStateException("No hay palabras de al menos " + PREFIX_LENGTH
					+ " letras en " + dictionaryFile);
		}

		existingPrefixes = new String[PROBES];
		missingPrefixes = new String[PROBES];
		for (int i = 0; i < PROBES; i++) {
			String prefix = sampled.get(i % sampled.size());
			existingPrefixes[i] = prefix;
			missingPrefixes[i] = prefix.substring(0, PREFIX_LENGTH - 1) + "qzx";
		}

		if (!trie.hasPrefix(existingPrefixes[0]) || trie.hasPrefix(missingPrefixes[0])) {
			throw new IllegalStateException("Los prefijos de prueba no son validos");
		}
	}

	@Benchmark
	public void triePrefixHit(Blackhole bh) {
		bh.consume(trie.hasPrefix(existingPrefixes[cursor++ & PROBE_MASK]));
	}

	@Benchmark
	public void triePrefixMiss(Blackhole bh) {
		bh.consume(trie.hasPrefix(missingPrefixes[cursor++ & PROBE_MASK]));
	}

	@Benchmark
	public void linearScanPrefixHit(Blackhole bh) {
		String prefix = existingPrefixes[cursor++ & PROBE_MASK];
		boolean found = false;
		for (int i = 0; i < words.length; i++) {
			if (words[i].startsWith(prefix)) {
				found = true;
				break;
			}
		}
		bh.consume(found);
	}
}
