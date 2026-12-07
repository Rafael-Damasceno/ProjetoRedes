package estruturas;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Tabela hash genérica com encadeamento separado (separate chaining) e
 * redimensionamento automático. Oferece insercao, consulta e remocao em O(1)
 * medio.
 *
 * @param <K> tipo da chave
 * @param <V> tipo do valor
 */
public class TabelaHash<K, V> {
    private static final int CAPACIDADE_INICIAL = 16;
    private static final double FATOR_CARGA_MAXIMO = 0.75;

    private List<Node<K, V>>[] buckets;
    private int size;

    @SuppressWarnings("unchecked")
    public TabelaHash() {
        this(CAPACIDADE_INICIAL);
    }

    @SuppressWarnings("unchecked")
    public TabelaHash(int capacidadeInicial) {
        if (capacidadeInicial <= 0) {
            throw new IllegalArgumentException("Capacidade inicial deve ser positiva.");
        }
        buckets = new ArrayList[capacidadeInicial];
        for (int i = 0; i < buckets.length; i++) {
            buckets[i] = new ArrayList<>();
        }
    }

    private int indice(K chave) {
        int h = (chave == null) ? 0 : chave.hashCode();
        return (h & 0x7FFFFFFF) % buckets.length;
    }

    private static class Node<K, V> {
        K chave;
        V valor;
        Node(K chave, V valor) {
            this.chave = chave;
            this.valor = valor;
        }
    }

    /**
     * Insere ou atualiza o valor associado à chave.
     */
    public void put(K chave, V valor) {
        if ((double) (size + 1) / buckets.length > FATOR_CARGA_MAXIMO) {
            redimensionar(buckets.length * 2);
        }

        int idx = indice(chave);
        for (Node<K, V> node : buckets[idx]) {
            if (chaveEquals(node.chave, chave)) {
                node.valor = valor; // atualiza
                return;
            }
        }
        buckets[idx].add(new Node<>(chave, valor));
        size++;
    }

    /**
     * Retorna o valor associado à chave, ou null se nao existir.
     */
    public V get(K chave) {
        int idx = indice(chave);
        for (Node<K, V> node : buckets[idx]) {
            if (chaveEquals(node.chave, chave)) {
                return node.valor;
            }
        }
        return null;
    }

    /**
     * Remove a chave e retorna o valor associado, ou null se nao existir.
     */
    public V remove(K chave) {
        int idx = indice(chave);
        List<Node<K, V>> bucket = buckets[idx];
        for (int i = 0; i < bucket.size(); i++) {
            Node<K, V> node = bucket.get(i);
            if (chaveEquals(node.chave, chave)) {
                bucket.remove(i);
                size--;
                return node.valor;
            }
        }
        return null;
    }

    public boolean containsKey(K chave) {
        return get(chave) != null;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Retorna todos os valores armazenados (ordem nao garantida).
     */
    public List<V> values() {
        List<V> resultado = new ArrayList<>(size);
        for (List<Node<K, V>> bucket : buckets) {
            for (Node<K, V> node : bucket) {
                resultado.add(node.valor);
            }
        }
        return resultado;
    }

    @SuppressWarnings("unchecked")
    private void redimensionar(int novaCapacidade) {
        List<Node<K, V>>[] antigos = buckets;
        buckets = new ArrayList[novaCapacidade];
        for (int i = 0; i < buckets.length; i++) {
            buckets[i] = new ArrayList<>();
        }
        size = 0;
        for (List<Node<K, V>> bucket : antigos) {
            for (Node<K, V> node : bucket) {
                put(node.chave, node.valor);
            }
        }
    }

    private static boolean chaveEquals(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }
}