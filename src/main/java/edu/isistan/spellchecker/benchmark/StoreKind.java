package edu.isistan.spellchecker.benchmark;

import edu.isistan.spellchecker.corrector.store.ArrayListWordStore;
import edu.isistan.spellchecker.corrector.store.HashSetWordStore;
import edu.isistan.spellchecker.corrector.store.TreeSetWordStore;
import edu.isistan.spellchecker.corrector.store.TrieWordStore;
import edu.isistan.spellchecker.corrector.store.WordStore;

public enum StoreKind {

	HASHSET {
		public WordStore create() {
			return new HashSetWordStore();
		}
	},

	TREESET {
		public WordStore create() {
			return new TreeSetWordStore();
		}
	},

	ARRAYLIST {
		public WordStore create() {
			return new ArrayListWordStore();
		}
	},

	TRIE {
		public WordStore create() {
			return new TrieWordStore();
		}
	};

	public abstract WordStore create();
}
