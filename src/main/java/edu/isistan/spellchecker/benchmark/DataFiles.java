package edu.isistan.spellchecker.benchmark;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import edu.isistan.spellchecker.tokenizer.TokenScanner;

public final class DataFiles {

	public static final String DATA_DIR_PROPERTY = "spellchecker.data.dir";

	private static final int MAX_PARENT_LEVELS = 4;

	private DataFiles() {
	}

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
