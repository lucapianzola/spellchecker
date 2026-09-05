# Spellchecker: decisiones de implementación y comparación de estructuras

## 1. Decisiones de implementación

### 1.1 TokenScanner

Iterador perezoso con un carácter de lookahead. Guarda el próximo carácter leído y, en cada `next()`, acumula en un `StringBuilder` mientras la clase del carácter (palabra / no-palabra) no cambie. Nunca carga el archivo entero en memoria.

Tres decisiones concretas, las tres de rendimiento. Este fue el punto crítico del proyecto: `SpellCheckerTest` impone un timeout de 500 ms a un test que incluye cargar el diccionario completo, y la versión directa no llegaba.

- **Buffer propio de 8 KB.** El scanner llena un `char[]` con `read(char[], int, int)` y avanza por índice, en vez de llamar a `Reader.read()` por carácter. `Dictionary.make` entrega un `FileReader` sin buffer, y el diccionario son 553 mil caracteres: una llamada por carácter atraviesa el `StreamDecoder` sincronizado del `InputStreamReader` 553 mil veces. Envolver en un `BufferedReader` reduce el costo pero no lo elimina, porque sigue habiendo 553 mil llamadas virtuales sincronizadas. Con lectura en bloque, `Dictionary.make("dictionary.txt")` tarda unos **130 ms** en JVM fría, y las tres pruebas de `SpellCheckerTest` juntas unos **300 ms**.
- **`StringBuilder`, reusado entre tokens.** Armar los tokens con `+=` sería cuadrático. Además, el diccionario genera unos 125 mil tokens, así que en vez de crear un `StringBuilder` por token se reusa uno solo con `setLength(0)`.
- **Validación temprana.** `null` se rechaza con `IllegalArgumentException` en la primera línea del constructor, antes de tocar el `Reader`.

Ningún token se descarta: la concatenación de todos los tokens reconstruye la entrada exacta. Eso es lo que permite al `SpellChecker` preservar sangrías, saltos de línea y puntuación del documento original, incluyendo el caso de que el primer token sea no-palabra (`Gettysburg.txt` arranca con cuatro espacios).

**Contradicción resuelta.** El javadoc de `TokenScanner.isWord` dice que el string vacío es una palabra válida, pero `TokenScannerTest.testIsWord` assertea `assertFalse(TokenScanner.isWord(""))`. Los tests no se modifican, así que se implementó `false` y se documentó la discrepancia en el código.

### 1.2 Dictionary y la estrategia de almacenamiento

El enunciado pide elegir una estructura, implementar además un árbol de prefijos y comparar las dos. El problema es que `Dictionary` es una clase concreta que los tests instancian directamente (`new Dictionary(new TokenScanner(r))`, `Dictionary.make(...)`), así que no se puede cambiar su tipo ni sus firmas.

La solución fue extraer el almacenamiento a una interfaz:

```java
public interface WordStore {
    void add(String word);
    boolean contains(String word);
    int size();
    String describe();
}
```

con cuatro implementaciones: `HashSetWordStore` (la de por defecto), `TreeSetWordStore`, `ArrayListWordStore` y `TrieWordStore`. `Dictionary` recibe una por un constructor adicional:

```java
public Dictionary(TokenScanner ts) { this(ts, new HashSetWordStore()); }
public Dictionary(TokenScanner ts, WordStore store) { ... }
```

El cambio es **aditivo**: ninguna firma existente se modificó, todos los tests provistos siguen compilando y pasando sin tocarlos, y a cambio se puede cargar el mismo diccionario en cuatro estructuras distintas y medirlas con el mismo código.

Otras dos decisiones:

- **Normalización en un solo lugar.** Se usa `toLowerCase(Locale.ROOT)` y no `toLowerCase()`. En locale turco `"I".toLowerCase()` devuelve `ı` (i sin punto), lo que cambiaría el conteo de palabras según la máquina donde corra el proyecto.
- **Filtrado.** Solo se guardan los tokens que `TokenScanner.isWord` acepta. Con eso, las 62550 líneas de `dictionary.txt` colapsan en las 60822 palabras únicas que exige `SpellCheckerTest`, sin ningún filtro adicional: el tokenizador nunca emite un token vacío, así que la línea en blanco final del archivo no cuenta.

### 1.3 El trie

Cada nodo representa un prefijo. Los hijos se guardan en un arreglo denso de **27 posiciones**: `a`-`z` en el índice `c - 'a'`, y el apóstrofe en el 26.

Un arreglo de 26 sería incorrecto por contrato. `TokenScanner.isWordCharacter` acepta cualquier `Character.isLetter`, o sea también letras acentuadas, griegas o cirílicas, además del apóstrofe que aparece en el diccionario real (`A's`, `it's`). Para los caracteres fuera del rango rápido cada nodo tiene un `HashMap` de overflow. Sobre `dictionary.txt`, que es ASCII puro, ese mapa nunca se instancia.

Tanto el arreglo como el mapa se crean de forma **perezosa**. Sin eso, las decenas de miles de hojas del trie reservarían un arreglo de 27 punteros cada una para no usarlo nunca, y el consumo de memoria se dispararía.

El conteo de palabras se mantiene en un contador que se incrementa solo al marcar como terminal un nodo que no lo era. Así `size()` es O(1) y la deduplicación case-insensitive sale gratis (`his` aparece dos veces en `smallDictionary.txt`, y `Any` / `any` colapsan).

Se agregó además `hasPrefix(String)`, que no forma parte de `WordStore` porque en las otras tres implementaciones sería API muerta. Es la operación que justifica la estructura, y está medida en la sección 3.

### 1.4 FileCorrector

`HashMap<String, Set<String>>`: clave la palabra mal escrita normalizada a minúsculas, valor un `TreeSet` con las sugerencias. La normalización de la clave hace la búsqueda case-insensitive en O(1) sin recorrer nada, y el `TreeSet` garantiza que las sugerencias salgan siempre en el mismo orden, cosa que importa porque el `SpellChecker` las numera en un menú y el usuario elige por número.

El parseo es línea a línea con `BufferedReader`. Se hace `trim()` de la línea completa y de cada mitad, así que los espacios alrededor de la línea y de la coma se ignoran, pero los espacios internos de la sugerencia se conservan (`inspite,in spite`). Se lanza `FormatException` si falta la coma, si hay más de una, o si alguna de las dos mitades queda vacía. Las líneas en blanco se saltean en vez de tratarse como error de formato.

### 1.5 SwapCorrector y Levenshtein: generar y probar

Los dos correctores usan el mismo enfoque: **generar los candidatos y consultarlos**, en lugar de recorrer el diccionario comparando.

- `SwapCorrector` genera los `L-1` intercambios de letras adyacentes y consulta cada uno. Descarta el candidato que coincide con la palabra original, que es lo que produce intercambiar dos letras iguales: no es una edición real.
- `Levenshtein` genera los `L` borrados, las `25L` sustituciones y las `26(L+1)` inserciones, y consulta cada uno. Las sustituciones saltean la identidad (`if (c == s.charAt(i)) continue`), porque si no una palabra que está en el diccionario se sugeriría a sí misma.

El alfabeto de Levenshtein es solo `a`-`z`, sin apóstrofe, como fija el javadoc de la clase. Consecuencia observable: aunque `it's` está en el diccionario, no se sugiere como corrección de `its`.

**Por qué no hace falta Locality-Sensitive Hashing.** El enunciado lo sugiere como técnica para reducir el espacio de búsqueda. Para edit distance uno no aporta: generar los candidatos cuesta `O(52L)` consultas contra una estructura con búsqueda casi constante, mientras que filtrar el diccionario con la matriz de programación dinámica cuesta `O(|D| · L · M)`. Con `|D| = 60822` y palabras de 7 letras eso es la diferencia entre unos 370 lookups y unos tres millones de operaciones. LSH tendría sentido recién para distancias mayores, donde la cantidad de candidatos generados explota exponencialmente.

### 1.6 SpellChecker

Recorre el documento con un `TokenScanner`. Los tokens no-palabra y las palabras que están en el diccionario se escriben tal cual; solo las palabras desconocidas disparan el menú interactivo.

El formato del menú y la numeración (`0` ignorar, `1` tipear un reemplazo, `2..n` las sugerencias) replican `__gettysburgh_input_simulation.txt`, que es la especificación del comportamiento esperado. El orden de las sugerencias es el del `TreeSet` que devuelve `matchCase`, o sea alfabético y estable entre corridas.

El reemplazo que tipea el usuario se escribe **verbatim**, sin pasarlo por `matchCase`. Lo confirma el archivo de salida esperado de Gettysburg: `Liberty`, `civil` y `highly` salen tal cual los ingresó el usuario.

### 1.7 Archivos agregados y encoding

- **`smallMisspellings.txt`**: lo referencia `FileCorrectorTest.testGetCorrection` pero no venía en el proyecto base, así que ese test fallaba con `FileNotFoundException` sin importar la implementación. Se creó con las tres entradas mínimas que satisfacen las aserciones.
- **`spacesMisspellings.txt`**: el archivo con espacios extra que pide el enunciado para los tests de `FileCorrector`.
- **Encoding.** `Corrector.java` venía en CP1252 con acentos, y el pom no fijaba encoding. Desde JDK 18 el default de `javac` es UTF-8, con lo que esos bytes son un error de compilación, no un warning. Se transliteraron los comentarios a ASCII (sin tocar una línea de código) y se fijó `project.build.sourceEncoding` en UTF-8, para que el build no dependa del encoding de la plataforma.

---

## 2. Complejidad temporal y espacial

Notación: `n` es la cantidad de palabras del diccionario y `L` el largo de la palabra consultada. La distinción importa: para claves de tipo `String` ninguna operación es realmente O(1), porque hashear y comparar cuestan O(L).

| Estructura | Inserción (promedio) | Inserción (peor caso) | Búsqueda (promedio) | Búsqueda (peor caso) | Espacio |
|---|---|---|---|---|---|
| `ArrayList` ordenado | O(1) amortizado + O(n log n · L) de compactación una sola vez | O(n) por realocación | O(L log n) | O(L log n) | O(n) referencias + los `String` |
| `TreeSet` (rojo-negro) | O(L log n) | O(L log n) | O(L log n) | O(L log n) | O(n) nodos, 4 referencias cada uno |
| `HashSet` | O(L) | O(L log n) | O(L) | O(L log n) | O(n) entradas + tabla al 75 % de carga |
| Trie | O(L) | O(L) | O(L) | O(L) | O(nodos), hasta 27 referencias por nodo |

Aclaraciones:

- El **peor caso de `HashSet`** era O(n) en Java 7. Desde Java 8 un bucket con demasiadas colisiones se convierte en un árbol rojo-negro, así que el peor caso real es O(L log n). Con `String.hashCode`, que está bien distribuido para palabras de un idioma, el caso promedio es el que manda.
- El **`ArrayList` ordenado** que se implementó carga en dos fases: `add` solo apendea, y la lista se ordena y deduplica una sola vez, de forma perezosa, en la primera consulta. La variante ingenua, sin ordenar y con `contains` lineal, es O(n·L) por consulta y O(n²·L) para construir con deduplicación: sobre 60822 palabras no termina en un tiempo razonable, por eso no se midió.
- El **trie** es la única estructura cuya búsqueda **no depende de `n`**. Duplicar el diccionario no cambia el costo de una consulta. A cambio paga un salto de puntero por letra, cada uno con alta probabilidad de fallo de caché.
- En el trie, una **búsqueda fallida corta apenas falla una arista**, mientras que el `HashSet` tiene que hashear la palabra completa antes de saber que no está.

Costo de los correctores, en cantidad de consultas al diccionario:

| Operación | Candidatos generados | Costo total |
|---|---|---|
| `SwapCorrector.getCorrections` | `L - 1` | O(L²) |
| `Levenshtein.getCorrections` | `L + 25L + 26(L+1) ≈ 52L` | O(L²) |
| Alternativa por programación dinámica | recorre el diccionario entero | O(n · L · M) |

Los dos correctores son O(L²) porque cada candidato se construye en O(L) y se consulta en O(L). La constante los separa: Levenshtein genera unas 52 veces más candidatos que Swap.

---

## 3. Eficiencia empírica

Medido con JMH 1.37. Cada combinación de benchmark y parámetros corre en su propia JVM (2 forks, 5 iteraciones de calentamiento y 5 de medición de un segundo cada una), con los resultados consumidos por un `Blackhole` para que el JIT no elimine el código medido. Salida completa en `benchmark-results.txt`; para reproducir, correr `BenchmarkRunner` desde el IDE.

Entorno: Intel Core i7-1065G7 (4 núcleos, 8 hilos), 16 GB RAM, Windows 11, OpenJDK 23.0.2 (Corretto). Es una notebook, no una máquina de laboratorio: los valores absolutos no son comparables contra otro equipo, pero las relaciones entre estructuras sí.

Diccionarios: `smallDictionary.txt` (32 palabras) y `dictionary.txt` (60822 palabras).

### 3.1 Búsqueda (`Dictionary.isWord`), ns por consulta

| Estructura | 32 palabras, hit | 32 palabras, miss | 60822 palabras, hit | 60822 palabras, miss |
|---|---|---|---|---|
| `HashSet` | **30,9 ± 4,2** | **39,0 ± 7,9** | **116,9 ± 14,9** | **137,7 ± 64,4** |
| Trie | 47,9 ± 8,6 | 45,6 ± 5,9 | 262,4 ± 38,9 | 250,5 ± 208,9 |
| `TreeSet` | 53,2 ± 6,1 | 64,5 ± 7,6 | 544,9 ± 60,3 | 635,3 ± 166,7 |
| `ArrayList` ordenado | 61,0 ± 7,5 | 100,9 ± 62,7 | 562,3 ± 126,0 | 631,0 ± 156,9 |

El `HashSet` gana en las cuatro columnas. Al pasar de 32 a 60822 palabras, el trie se degrada 5,5x, el `HashSet` 3,8x, y `TreeSet` y `ArrayList` unas 10x. Que el trie empeore con `n` cuando su complejidad es O(L) e independiente de `n` no contradice la teoría: lo que crece es la cantidad de fallos de caché, porque los 171594 nodos ya no entran en los niveles rápidos.

Un detalle sobre las búsquedas fallidas de esta tabla: los candidatos que no existen se construyen como *palabra real + sufijo `qzx`*. Eso obliga al trie a recorrer la palabra completa antes de fallar, o sea que es su **peor caso** de miss. La sección 3.3 muestra qué pasa cuando los fallos divergen temprano.

### 3.2 Construcción del diccionario, ms

| Estructura | 32 palabras | 60822 palabras |
|---|---|---|
| `ArrayList` ordenado | 0,003 | **7,4 ± 0,7** |
| `HashSet` | **0,001** | **7,8 ± 1,4** |
| Trie | 0,002 | 10,6 ± 1,9 |
| `TreeSet` | 0,002 | 20,3 ± 1,8 |

Solo mide poblar la estructura: las palabras se leen del disco una vez en el `@Setup`. El `ArrayList` empata con el `HashSet` porque carga en dos fases (apendear y ordenar una sola vez), lo que aprovecha memoria contigua. El `TreeSet` paga 60822 rebalanceos.

### 3.3 Correctores sobre el diccionario grande, µs por palabra

| Corrector | con `HashSet` | con Trie |
|---|---|---|
| `SwapCorrector` | 1,29 ± 0,18 | 1,19 ± 0,18 |
| `Levenshtein` | 143,5 ± 57,3 | **97,9 ± 20,4** |

Dos cosas para leer acá.

La primera confirma la teoría de la sección 2: Levenshtein cuesta unas **111 veces** más que Swap, contra las ~52 veces que predice la relación de candidatos generados. La diferencia extra son las asignaciones de `String` intermedios y las inserciones al `TreeSet` de resultados, que Swap casi no paga.

La segunda es contraintuitiva y es el resultado más interesante de la medición: **Levenshtein es 1,5x más rápido con el trie que con el `HashSet`**, aunque una consulta suelta al trie sea 2x más lenta (tabla 3.1). El motivo es la forma de los candidatos. Levenshtein genera cosas como `bberation`, `cberation`, `dberation` a partir de `aberation`: divergen en la primera o segunda letra, y el trie corta ahí, tras uno o dos saltos de puntero. El `HashSet`, en cambio, tiene que hashear la palabra completa antes de poder decir que no está. Sobre una carga dominada por fallos que divergen temprano, la estructura que puede abandonar antes gana.

En `SwapCorrector` la diferencia entre las dos estructuras queda dentro del error: son 6 o 7 consultas por palabra, muy poco trabajo para separarlas.

### 3.4 Consulta por prefijo, ns

| Operación | Tiempo |
|---|---|
| `TrieWordStore.hasPrefix`, prefijo existente | **19,3 ± 6,2** |
| `TrieWordStore.hasPrefix`, prefijo inexistente | 25,1 ± 13,7 |
| Barrido lineal equivalente sobre las 60822 palabras | 116545 ± 36935 |

Un factor de **6000x**. Y el barrido es la versión optimista: recorre un `String[]` contiguo y corta en la primera coincidencia. Iterar un `HashSet` de verdad, con sus saltos de puntero entre entradas, sería peor.

### 3.5 Memoria retenida con `dictionary.txt`

| Estructura | MB |
|---|---|
| `ArrayList` ordenado | **3,4** |
| `TreeSet` | 5,4 |
| `HashSet` | 5,8 |
| Trie | 19,2 (171594 nodos) |

Medición aproximada, comparando memoria usada antes y después de la carga con varios ciclos de GC en el medio (clase `MemoryReport`). Sirve para comparar órdenes de magnitud, no para reportar bytes exactos.

El trie cuesta **3,3 veces** más que el `HashSet`. Compartir prefijos ahorra caracteres, pero cada nodo es un objeto con un arreglo de 27 referencias, y eso pesa mucho más que los caracteres que ahorra. Sin la creación perezosa de ese arreglo la diferencia sería bastante peor.

---

## 4. Justificación

**Para este spellchecker, `HashSet`.** Es la estructura por defecto de `Dictionary`. Gana en búsqueda con los dos tamaños de diccionario, empata en construcción y usa 3,3 veces menos memoria que el trie. El proyecto solo necesita responder "¿está esta palabra?", que es exactamente para lo que sirve una tabla de hash, y no necesita nada de lo que el trie o el `TreeSet` ofrecen de más.

**`ArrayList` ordenado y `TreeSet` quedan descartados** para este caso. El `ArrayList` es el que menos memoria usa y construye rápido, pero busca 5 veces más lento que el `HashSet` y solo funciona bien si la carga es en bloque: cualquier inserción posterior invalida el orden. El `TreeSet` es el peor de los cuatro en búsqueda y construcción, y su única ventaja, mantener las palabras ordenadas, acá no se usa. Tendría sentido si hubiera que listar el diccionario alfabéticamente o resolver consultas por rango.

**El trie conviene cuando la carga cambia de forma.** Tres escenarios donde da vuelta el resultado:

1. **Consultas por prefijo.** Autocompletado, sugerencias mientras se tipea, o listar todas las palabras que empiezan con algo. El `HashSet` no puede responderlo mejor que recorriendo el diccionario entero: 6000 veces más lento (sección 3.4). Acá no hay comparación posible, es una operación que una estructura soporta y la otra no.

2. **Cargas dominadas por fallos que divergen temprano**, que es justo lo que hace `Levenshtein`. Ahí el trie fue 1,5x más rápido que el `HashSet` (sección 3.3), a pesar de perder 2x en una consulta aislada. La extensión natural sería podar la generación de candidatos con `hasPrefix`: si `abc` no es prefijo de ninguna palabra, no tiene sentido generar nada que empiece con `abc`. Con edit distance uno el ahorro es chico porque los candidatos son pocos; con distancia dos o tres, donde la cantidad explota, esa poda es la diferencia entre viable e inviable. Quedó fuera del alcance de la consigna, pero es la razón de fondo por la que un corrector serio usa un trie.

3. **Diccionarios que crecen mucho.** El costo de consulta del trie es O(L) y no depende de `n`. La degradación medida al pasar de 32 a 60822 palabras es por caché, no por complejidad, y se aplana. El `HashSet` mantiene su O(1) siempre que la tabla se redimensione, cosa que cuesta memoria y pausas.

**En producción, lo razonable es combinar.** `HashSet` para el chequeo ortográfico, que es la operación caliente y la que se ejecuta una vez por palabra del documento, y un trie al lado para autocompletado y para podar la generación de candidatos del corrector. Los 19 MB del trie se justifican solo si esas dos funcionalidades existen; para el alcance de este trabajo, no.

Una última observación, sobre el diseño más que sobre las estructuras: el mayor problema de rendimiento del proyecto no fue elegir mal la estructura de datos, sino el I/O. Leer las 553 mil letras del diccionario de a un carácter hacía que el test de Gettysburg se pasara de sus 500 ms con cualquiera de las cuatro estructuras. Pasar a lectura en bloques de 8 KB dejó las tres pruebas de `SpellCheckerTest` en unos 300 ms. La diferencia entre la mejor y la peor estructura, en esa misma carga, es de unos 13 ms de construcción más un puñado de microsegundos de consultas. El cuello de botella estaba en otro lado.
