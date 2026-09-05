package edu.isistan.spellchecker.corrector.store;

/**
 * Estrategia de almacenamiento de las palabras del diccionario.
 * <p>
 * Existe para poder comparar empiricamente distintas estructuras de datos
 * (HashSet, TreeSet, ArrayList ordenado, trie de prefijos) sin cambiar
 * ninguna de las firmas publicas de {@link edu.isistan.spellchecker.corrector.Dictionary}
 * que usan los tests provistos por la catedra.
 * <p>
 * Contrato: las palabras llegan siempre normalizadas (minusculas) por el
 * Dictionary. Las implementaciones no vuelven a normalizar.
 */
public interface WordStore {

	/**
	 * Agrega una palabra ya normalizada. Agregar dos veces la misma palabra
	 * no debe alterar el resultado de {@link #size()}.
	 *
	 * @param word palabra normalizada, nunca null ni vacia
	 */
	void add(String word);

	/**
	 * @param word palabra normalizada
	 * @return true si la palabra fue agregada previamente
	 */
	boolean contains(String word);

	/**
	 * @return cantidad de palabras distintas almacenadas
	 */
	int size();

	/**
	 * @return nombre corto de la estructura, para los reportes de benchmark
	 */
	String describe();
}
