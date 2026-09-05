package edu.isistan.spellchecker.corrector.store;

import java.util.HashMap;
import java.util.Map;

public class TrieWordStore implements WordStore {

	private static final int FAST_ALPHABET = 27;
	private static final int APOSTROPHE_INDEX = 26;

	private final TrieNode root = new TrieNode();
	private int words = 0;

	public void add(String word) {
		TrieNode node = root;
		for (int i = 0; i < word.length(); i++) {
			node = node.childFor(word.charAt(i), true);
		}
		if (!node.terminal) {
			node.terminal = true;
			words++;
		}
	}

	public boolean contains(String word) {
		TrieNode node = find(word);
		return node != null && node.terminal;
	}

	public int size() {
		return words;
	}

	public String describe() {
		return "Trie";
	}

	public boolean hasPrefix(String prefix) {
		return find(prefix) != null;
	}

	public int countNodes() {
		return root.countNodes();
	}

	private TrieNode find(String s) {
		TrieNode node = root;
		for (int i = 0; i < s.length(); i++) {
			node = node.childFor(s.charAt(i), false);
			if (node == null) {
				return null;
			}
		}
		return node;
	}

	private static int fastIndex(char c) {
		if (c >= 'a' && c <= 'z') {
			return c - 'a';
		}
		if (c == '\'') {
			return APOSTROPHE_INDEX;
		}
		return -1;
	}

	private static final class TrieNode {

		private TrieNode[] fast;
		private Map<Character, TrieNode> overflow;
		private boolean terminal;

		TrieNode childFor(char c, boolean create) {
			int index = fastIndex(c);
			if (index >= 0) {
				if (fast == null) {
					if (!create) {
						return null;
					}
					fast = new TrieNode[FAST_ALPHABET];
				}
				if (fast[index] == null && create) {
					fast[index] = new TrieNode();
				}
				return fast[index];
			}
			if (overflow == null) {
				if (!create) {
					return null;
				}
				overflow = new HashMap<Character, TrieNode>(4);
			}
			TrieNode child = overflow.get(Character.valueOf(c));
			if (child == null && create) {
				child = new TrieNode();
				overflow.put(Character.valueOf(c), child);
			}
			return child;
		}

		int countNodes() {
			int total = 1;
			if (fast != null) {
				for (int i = 0; i < fast.length; i++) {
					if (fast[i] != null) {
						total += fast[i].countNodes();
					}
				}
			}
			if (overflow != null) {
				for (TrieNode child : overflow.values()) {
					total += child.countNodes();
				}
			}
			return total;
		}
	}
}
