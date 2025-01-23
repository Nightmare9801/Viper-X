package LastSubmission2;

import java.util.Arrays;
import java.util.Objects;

public final class DynamicArray<Element> {
    Object[] array;
    private static final int INITIAL_MINIMUM_SIZE = 10;
    private int size;

    /**
     * Returns the size of the DynamicArray
     *
     * @return size
     */
    public int getSize() {
        return size;
    }

    /**
     * Returns the internal array of the Dynamic Array
     *
     * @return array
     */
    public Object[] getArray() {
        return Arrays.copyOf(this.array, size);
    }

    /**
     * Default Constructor with the initial minimum size
     */
    public DynamicArray() {
        this(INITIAL_MINIMUM_SIZE);
    }

    /**
     * Constructor that creates a dynamic array with the size specified
     *
     * @param size Starting size of the internal array
     */
    public DynamicArray(int size) {
        this.array = new Object[Math.max(size, INITIAL_MINIMUM_SIZE)];
        this.size = 0;
    }

    /**
     * Adds an element to the dynamic array
     *
     * @param element Element to be added
     */
    public void add(Element element) {
        if(size == this.array.length) {
            resize(this.size << 1);
        }
        this.array[size++] = element;
    }

    /**
     * Returns the element at a given index
     *
     * @param idx The index of the element to be returned
     * @return Element at the specified index
     */
    public Element get(int idx) {
        return (Element) this.array[idx];
    }

    /**
     * Sets an element at a given index
     *
     * @param idx The specified index at which the element will be replaced.
     * @param newElement The new element
     */
    public void set(int idx, Element newElement) {
        if(idx > 0 && idx < size) this.array[idx] = newElement;
    }

    /**
     * Reverses the entire dynamic array
     */
    public void reverse() {
        int sizeK = size >>> 1;
        int i = 0;
        while(i < sizeK) {
            Object temp = this.array[i];
            int o = size - i - 1;
            this.array[i] = this.array[o];
            this.array[o] = temp;
            ++i;
        }
    }

    /**
     * Removes the element at a given index
     *
     * @param idx The index of the element to be removed
     * @return The removed element
     */
    public Element remove(int idx) {
        Element oldElement = (Element) this.array[idx];
        System.arraycopy(array, idx + 1, array, idx, size - idx - 1);
        this.array[--size] = null;
        return oldElement;

    }

    /**
     * Clears the entire array and reduces internal array size to the initial minimum size
     */
    public void clear() {
        this.array = new Object[INITIAL_MINIMUM_SIZE];
        this.size = 0;
    }

    /**
     * Checks if an element is present in the dnamic array
     *
     * @param elem The element whose prsence is to be checked
     * @return A flag indicating whether the element is found or not.
     */
    public boolean contains(Element elem) {
        for(int i = 0; i < size; i++) {
            if(array[i].equals(elem)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Resizes the internal array to a desired length
     *
     * @param requiredLength The new length of the internal array.
     */
    public void resize(int requiredLength) {
        array = Arrays.copyOf(array, requiredLength);
    }

    /**
     * Sorts the elements in the dynamic array using natural ordering.
     */
    public void sort() {
        Arrays.sort((Element[]) array, 0, size, null); // Sort only up to the current size
    }

    /**
     * Sorts the elements in the dynamic array using a custom comparator.
     *
     * @param comparator Comparator to define the sort order
     */
    public void sort(java.util.Comparator<? super Element> comparator) {
        Arrays.sort((Element[]) array, 0, size, comparator);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        DynamicArray<?> that = (DynamicArray<?>) o;
        return size == that.size && Objects.deepEquals(array, that.array);
    }

    @Override
    public int hashCode() {
        return Objects.hash(Arrays.hashCode(array), size);
    }

    @Override
    public String toString() {
        return "DynamicArray{" +
                "array=" + Arrays.toString(array) +
                ", INITIAL_MINIMUM_SIZE=" + INITIAL_MINIMUM_SIZE +
                ", size=" + size +
                '}';
    }
}