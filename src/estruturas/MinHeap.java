package estruturas;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Min-heap (monticulo minimo) baseado em array. O menor elemento (segundo a
 * ordem natural ou um Comparador) fica sempre na raiz e e removido primeiro.
 * Operacoes de insercao e remocao em O(log n).
 *
 * @param <T> tipo dos elementos (deve ser Comparable quando nao houver comparador)
 */
public class MinHeap<T extends Comparable<T>> {
    private final List<T> heap;
    private final Comparator<? super T> comparador;

    public MinHeap() {
        this(Comparator.naturalOrder());
    }

    public MinHeap(Comparator<? super T> comparador) {
        this.heap = new ArrayList<>();
        this.comparador = comparador;
    }

    /**
     * Insere um elemento no heap.
     */
    public void offer(T valor) {
        if (valor == null) {
            throw new NullPointerException("Nao e permitido inserir null no heap.");
        }
        heap.add(valor);
        siftUp(heap.size() - 1);
    }

    /**
     * Remove e retorna o elemento de menor prioridade (raiz).
     * @throws NoSuchElementException se o heap estiver vazio
     */
    public T poll() {
        if (heap.isEmpty()) {
            throw new NoSuchElementException("Heap vazio.");
        }
        T min = heap.get(0);
        int ultimo = heap.size() - 1;
        heap.set(0, heap.get(ultimo));
        heap.remove(ultimo);
        if (!heap.isEmpty()) {
            siftDown(0);
        }
        return min;
    }

    /**
     * Retorna o elemento de menor prioridade sem remover.
     * @throws NoSuchElementException se o heap estiver vazio
     */
    public T peek() {
        if (heap.isEmpty()) {
            throw new NoSuchElementException("Heap vazio.");
        }
        return heap.get(0);
    }

    public int size() {
        return heap.size();
    }

    public boolean isEmpty() {
        return heap.isEmpty();
    }

    private void siftUp(int indice) {
        T valor = heap.get(indice);
        while (indice > 0) {
            int pai = (indice - 1) / 2;
            if (comparador.compare(valor, heap.get(pai)) >= 0) break;
            heap.set(indice, heap.get(pai));
            indice = pai;
        }
        heap.set(indice, valor);
    }

    private void siftDown(int indice) {
        int tamanho = heap.size();
        while (true) {
            int esquerda = 2 * indice + 1;
            int direita = 2 * indice + 2;
            int menor = indice;

            if (esquerda < tamanho && comparador.compare(heap.get(esquerda), heap.get(menor)) < 0) {
                menor = esquerda;
            }
            if (direita < tamanho && comparador.compare(heap.get(direita), heap.get(menor)) < 0) {
                menor = direita;
            }
            if (menor == indice) break;

            T tmp = heap.get(indice);
            heap.set(indice, heap.get(menor));
            heap.set(menor, tmp);
            indice = menor;
        }
    }
}