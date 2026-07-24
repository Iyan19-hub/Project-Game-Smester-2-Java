import java.util.ArrayList;
import java.util.List;

/**
 * Custom Hash Table implementation using chaining (linked lists) for collision resolution.
 * Academic requirements: showcases hash table mapping and operations.
 */
public class MyHashTable<K, V> {
    public static class Entry<K, V> {
        public final K key;
        public V value;
        public Entry<K, V> next;

        public Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Entry<K, V>[] table;
    private int capacity;
    private int size;
    private static final float LOAD_FACTOR_THRESHOLD = 0.75f;

    @SuppressWarnings("unchecked")
    public MyHashTable() {
        this.capacity = 16;
        this.table = new Entry[capacity];
        this.size = 0;
    }

    private int getBucketIndex(K key) {
        int hashCode = (key == null) ? 0 : key.hashCode();
        int index = hashCode % capacity;
        if (index < 0) {
            index += capacity;
        }
        return index;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public V get(K key) {
        int bucketIndex = getBucketIndex(key);
        Entry<K, V> head = table[bucketIndex];
        while (head != null) {
            if ((key == null && head.key == null) || (key != null && key.equals(head.key))) {
                return head.value;
            }
            head = head.next;
        }
        return null;
    }

    public boolean containsKey(K key) {
        int bucketIndex = getBucketIndex(key);
        Entry<K, V> head = table[bucketIndex];
        while (head != null) {
            if ((key == null && head.key == null) || (key != null && key.equals(head.key))) {
                return true;
            }
            head = head.next;
        }
        return false;
    }

    public void put(K key, V value) {
        int bucketIndex = getBucketIndex(key);
        Entry<K, V> head = table[bucketIndex];
        while (head != null) {
            if ((key == null && head.key == null) || (key != null && key.equals(head.key))) {
                head.value = value;
                return;
            }
            head = head.next;
        }

        // Key is new, insert it
        Entry<K, V> newEntry = new Entry<>(key, value, table[bucketIndex]);
        table[bucketIndex] = newEntry;
        size++;

        // Resize if threshold crossed
        if ((float) size / capacity >= LOAD_FACTOR_THRESHOLD) {
            resize();
        }
    }

    public V remove(K key) {
        int bucketIndex = getBucketIndex(key);
        Entry<K, V> head = table[bucketIndex];
        Entry<K, V> prev = null;

        while (head != null) {
            if ((key == null && head.key == null) || (key != null && key.equals(head.key))) {
                if (prev != null) {
                    prev.next = head.next;
                } else {
                    table[bucketIndex] = head.next;
                }
                size--;
                return head.value;
            }
            prev = head;
            head = head.next;
        }
        return null;
    }

    public List<K> keys() {
        List<K> keyList = new ArrayList<>();
        for (int i = 0; i < capacity; i++) {
            Entry<K, V> entry = table[i];
            while (entry != null) {
                keyList.add(entry.key);
                entry = entry.next;
            }
        }
        return keyList;
    }

    public List<Entry<K, V>> entrySet() {
        List<Entry<K, V>> entries = new ArrayList<>();
        for (int i = 0; i < capacity; i++) {
            Entry<K, V> entry = table[i];
            while (entry != null) {
                entries.add(entry);
                entry = entry.next;
            }
        }
        return entries;
    }

    public void clear() {
        for (int i = 0; i < capacity; i++) {
            table[i] = null;
        }
        size = 0;
    }

    @SuppressWarnings("unchecked")
    private void resize() {
        int oldCapacity = capacity;
        Entry<K, V>[] oldTable = table;

        capacity = oldCapacity * 2;
        table = new Entry[capacity];
        size = 0;

        for (int i = 0; i < oldCapacity; i++) {
            Entry<K, V> entry = oldTable[i];
            while (entry != null) {
                put(entry.key, entry.value);
                entry = entry.next;
            }
        }
    }
}
