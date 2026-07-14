package com.vgctopcut.parsing;

import java.util.*;

/**
 * A {@code List<String>} of name tokens that normalizes (via {@link TextNormalizer#norm}) every
 * element as it's inserted, so tokens can be compared for accent/case-insensitive matching.
 */
public class Token implements List<String> {
    private final List<String> nameTokens = new ArrayList<>();

    @Override
    public int size() {
        return nameTokens.size();
    }

    /** Normalizes {@code token} before appending it. */
    @Override
    public boolean add(String token) {
        return nameTokens.add(normToken(token));
    }

    @Override
    public boolean contains(Object o) {
        return this.nameTokens.contains(o);
    }

    @Override
    public boolean isEmpty() {
        return nameTokens.isEmpty();
    }

    private String normToken(String token) {
        return TextNormalizer.norm(token);
    }

    @Override
    public Iterator<String> iterator() {
        return nameTokens.iterator();
    }

    @Override
    public Object[] toArray() {
        return nameTokens.toArray();
    }

    @Override
    public <T> T[] toArray(T[] a) {
        return nameTokens.toArray(a);
    }

    @Override
    public boolean remove(Object o) {
        return nameTokens.remove(o);
    }

    /** Normalizes each element of {@code c} before appending it. */
    @Override
    public boolean addAll(Collection<? extends String> c) {
        boolean changed = false;
        for (String s : c) {
            if (nameTokens.add(normToken(s))) changed = true;
        }
        return changed;
    }

    /** Normalizes each element of {@code c} before inserting it starting at {@code index}. */
    @Override
    public boolean addAll(int index, Collection<? extends String> c) {
        int i = index;
        for (String s : c) {
            nameTokens.add(i++, normToken(s));
        }
        return !c.isEmpty();
    }

    @Override
    public void clear() {
        nameTokens.clear();
    }

    @Override
    public boolean equals(Object o) {
        return nameTokens.equals(o);
    }

    @Override
    public int hashCode() {
        return nameTokens.hashCode();
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        return nameTokens.retainAll(c);
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        return nameTokens.removeAll(c);
    }

    @Override
    public boolean containsAll(Collection<?> c) {
        return nameTokens.containsAll(c);
    }

    @Override
    public String get(int index) {
        return nameTokens.get(index);
    }

    /** Normalizes {@code element} before storing it at {@code index}. */
    @Override
    public String set(int index, String element) {
        return nameTokens.set(index, normToken(element));
    }

    /** Normalizes {@code element} before inserting it at {@code index}. */
    @Override
    public void add(int index, String element) {
        nameTokens.add(index, normToken(element));
    }

    @Override
    public String remove(int index) {
        return nameTokens.remove(index);
    }

    @Override
    public int indexOf(Object o) {
        return nameTokens.indexOf(o);
    }

    @Override
    public int lastIndexOf(Object o) {
        return nameTokens.lastIndexOf(o);
    }

    @Override
    public ListIterator<String> listIterator() {
        return nameTokens.listIterator();
    }

    @Override
    public ListIterator<String> listIterator(int index) {
        return nameTokens.listIterator(index);
    }

    @Override
    public List<String> subList(int fromIndex, int toIndex) {
        return nameTokens.subList(fromIndex, toIndex);
    }
}
