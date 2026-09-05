package edu.isistan.spellchecker.benchmark;

import java.io.IOException;

import edu.isistan.spellchecker.corrector.Dictionary;
import edu.isistan.spellchecker.corrector.store.TrieWordStore;
import edu.isistan.spellchecker.corrector.store.WordStore;

/**
 * Reporte de memoria retenida por cada estructura, para la tabla del informe.
 * <p>
 * No es un benchmark de JMH: mide espacio, no tiempo. La medicion se hace
 * comparando la memoria usada antes y despues de cargar el diccionario, con
 * varios ciclos de recoleccion en el medio. Es una aproximacion, no una
 * medicion exacta: sirve para comparar ordenes de magnitud entre estructuras,
 * no para reportar bytes al detalle.
 * <p>
 * Correr con -Xmx1g y sin otras aplicaciones pesadas abiertas.
 */
public final class MemoryReport {

	/** Ciclos de GC antes de cada medicion. */
	private static final int GC_CYCLES = 4;

	private static final String DICTIONARY = "dictionary.txt";

	private MemoryReport() {
	}

	public static void main(String[] args) throws IOException {
		String path = DataFiles.resolve(DICTIONARY);
		System.out.println("Diccionario: " + path);
		System.out.println();
		System.out.printf("%-20s %12s %12s%n", "Estructura", "Palabras", "MB retenidos");

		for (StoreKind kind : StoreKind.values()) {
			long before = usedMemory();
			WordStore store = kind.create();
			Dictionary dict = Dictionary.make(path, store);
			long after = usedMemory();

			System.out.printf("%-20s %12d %12.1f%n",
					store.describe(),
					dict.getNumWords(),
					(after - before) / (1024.0 * 1024.0));

			if (store instanceof TrieWordStore) {
				System.out.println("  nodos del trie: " + ((TrieWordStore) store).countNodes());
			}
			// Se mantiene viva la referencia hasta despues de medir.
			if (dict.getNumWords() < 0) {
				throw new IllegalStateException("imposible");
			}
		}
	}

	private static long usedMemory() {
		Runtime runtime = Runtime.getRuntime();
		for (int i = 0; i < GC_CYCLES; i++) {
			runtime.gc();
		}
		return runtime.totalMemory() - runtime.freeMemory();
	}
}
