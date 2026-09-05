package edu.isistan.spellchecker.benchmark;

import java.io.File;

import org.openjdk.jmh.results.format.ResultFormatType;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

public final class BenchmarkRunner {

	private static final String RESULT_FILE = "benchmark-results.txt";

	private BenchmarkRunner() {
	}

	public static void main(String[] args) throws RunnerException {
		String dataDir = new File(DataFiles.resolve("dictionary.txt")).getParent();

		OptionsBuilder builder = new OptionsBuilder();
		if (args.length > 0) {
			for (String pattern : args) {
				builder.include(pattern);
			}
		} else {
			builder.include(DictionaryLookupBenchmark.class.getSimpleName());
			builder.include(DictionaryBuildBenchmark.class.getSimpleName());
			builder.include(CorrectorBenchmark.class.getSimpleName());
			builder.include(TriePrefixBenchmark.class.getSimpleName());
		}

		Options options = builder
				.jvmArgsAppend("-D" + DataFiles.DATA_DIR_PROPERTY + "=" + dataDir)
				.resultFormat(ResultFormatType.TEXT)
				.result(new File(dataDir, RESULT_FILE).getAbsolutePath())
				.shouldFailOnError(true)
				.build();

		new Runner(options).run();

		System.out.println();
		System.out.println("Resultados en " + new File(dataDir, RESULT_FILE).getAbsolutePath());
	}
}
