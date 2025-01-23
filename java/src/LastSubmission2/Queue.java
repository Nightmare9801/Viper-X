package LastSubmission2;

import java.util.NoSuchElementException;

/**
 * A high-performance, bytecode-optimized implementation of a circular queue.
 */
public class Queue<T> {

    private Object[] elements;
    private int head = 0;
    private int tail = 0;
    private int size = 0;

    /**
     * Creates a new queue with the specified initial capacity.
     *
     * @param capacity the initial capacity of the queue
     */
    public Queue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }
        elements = new Object[capacity];
    }

    /**
     * Adds an element to the end of the queue.
     *
     * @param element the element to add
     * @throws IllegalStateException if the queue is full
     */
    public void enqueue(T element) {
        if (size == elements.length) {
            throw new IllegalStateException("Queue is full");
        }
        elements[tail] = element;
        tail = (tail + 1) % elements.length;
        size++;
    }

    /**
     * Removes and returns the element at the front of the queue.
     *
     * @return the element at the front of the queue
     * @throws NoSuchElementException if the queue is empty
     */
    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (size == 0) {
            throw new NoSuchElementException("Queue is empty");
        }
        T element = (T) elements[head];
        elements[head] = null; // Avoid memory leaks
        head = (head + 1) % elements.length;
        size--;
        return element;
    }

    /**
     * Returns the element at the front of the queue without removing it.
     *
     * @return the element at the front of the queue
     * @throws NoSuchElementException if the queue is empty
     */
    @SuppressWarnings("unchecked")
    public T peek() {
        if (size == 0) {
            throw new NoSuchElementException("Queue is empty");
        }
        return (T) elements[head];
    }

    /**
     * Returns the current size of the queue.
     *
     * @return the size of the queue
     */
    public int size() {
        return size;
    }

    /**
     * Checks if the queue is empty.
     *
     * @return true if the queue is empty, false otherwise
     */
    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Clears the queue by removing all elements.
     */
    public void clear() {
        for (int i = 0; i < size; i++) {
            elements[(head + i) % elements.length] = null;
        }
        head = 0;
        tail = 0;
        size = 0;
    }
}

