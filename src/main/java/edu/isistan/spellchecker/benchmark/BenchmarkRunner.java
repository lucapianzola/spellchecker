package edu.isistan.spellchecker.benchmark;

import java.io.File;

import org.openjdk.jmh.results.format.ResultFormatType;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

/**
 * Punto de entrada de los benchmarks.
 * <p>
 * Se corre directamente desde el IDE, con click derecho sobre esta clase. No
 * hace falta el uber-jar de JMH ni la linea de comandos.
 * <p>
 * Sin argumentos corre los cuatro benchmarks. Con un argumento, lo usa como
 * expresion regular para filtrar, por ejemplo:
 * <pre>
 * DictionaryLookupBenchmark
 * .*lookupMiss
 * </pre>
 * Los resultados quedan en benchmark-results.txt, en la raiz del proyecto.
 */
public final class BenchmarkRunner {

	private static final String RESULT_FILE = "benchmark-results.txt";

	private BenchmarkRunner() {
	}

	public static void main(String[] args) throws RunnerException {
		// Se resuelve la ubicacion de los .txt aca y se le pasa a las JVM
		// hijas: el fork hereda el directorio de trabajo, pero pasarlo
		// explicito hace que el benchmark funcione desde cualquier lado.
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
