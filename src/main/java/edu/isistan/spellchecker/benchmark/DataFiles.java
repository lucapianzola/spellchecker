package edu.isistan.spellchecker.benchmark;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import edu.isistan.spellchecker.tokenizer.TokenScanner;

/**
 * Ubica los archivos de datos que usan los benchmarks.
 * <p>
 * Los .txt viven en la raiz del proyecto y se abren con path relativo, o sea
 * que dependen del directorio de trabajo. JMH forkea una JVM por benchmark y
 * la hija hereda el directorio del proceso padre, asi que alcanza con que el
 * IDE lo tenga bien configurado. Igual se busca hacia arriba en el arbol y se
 * falla con un mensaje explicito, porque el sintoma por defecto seria un
 * FileNotFoundException dentro del setup, que JMH reporta de forma confusa.
 */
public final class DataFiles {

	/** Permite forzar la ubicacion: -Dspellchecker.data.dir=... */
	public static final String DATA_DIR_PROPERTY = "spellchecker.data.dir";

	/** Cuantos niveles se sube buscando la raiz del proyecto. */
	private static final int MAX_PARENT_LEVELS = 4;

	private DataFiles() {
	}

	/**
	 * @param fileName nombre del archivo, por ejemplo dictionary.txt
	 * @return el path absoluto del archivo
	 * @throws IllegalStateException si no se encuentra
	 */
	public static String resolve(String fileName) {
		String configured = System.getProperty(DATA_DIR_PROPERTY);
		if (configured != null) {
			File candidate = new File(configured, fileName);
			if (candidate.isFile()) {
				return candidate.getAbsolutePath();
			}
			throw new IllegalStateException("No existe " + candidate.getAbsolutePath()
					+ " (definido por -D" + DATA_DIR_PROPERTY + ")");
		}

		File dir = new File(System.getProperty("user.dir"));
		for (int level = 0; level <= MAX_PARENT_LEVELS && dir != null; level++) {
			File candidate = new File(dir, fileName);
			if (candidate.isFile()) {
				return candidate.getAbsolutePath();
			}
			dir = dir.getParentFile();
		}

		throw new IllegalStateException("No se encontro " + fileName
				+ " partiendo de " + System.getProperty("user.dir")
				+ ". Corre los benchmarks con el directorio de trabajo en la raiz"
				+ " del proyecto, o pasa -D" + DATA_DIR_PROPERTY + "=<ruta>.");
	}

	/**
	 * Lee las palabras validas de un archivo, normalizadas y sin repetir.
	 * Se usa para poblar los stores en los benchmarks de construccion y para
	 * armar los conjuntos de consulta.
	 *
	 * @param fileName nombre del archivo de diccionario
	 * @return las palabras, en el orden en que aparecen en el archivo
	 */
	public static String[] readWords(String fileName) throws IOException {
		Reader reader = new FileReader(resolve(fileName));
		try {
			TokenScanner scanner = new TokenScanner(reader);
			List<String> words = new ArrayList<String>();
			while (scanner.hasNext()) {
				String token = scanner.next();
				if (TokenScanner.isWord(token)) {
					words.add(token.toLowerCase(Locale.ROOT));
				}
			}
			return words.toArray(new String[words.size()]);
		} finally {
			reader.close();
		}
	}
}
