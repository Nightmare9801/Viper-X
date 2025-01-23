package LastSubmission2;

public class FenwickTree {
    private final int[] tree; // Use final for fixed-size arrays

    // Constructor to initialize the tree with given size
    public FenwickTree(int size) {
        if (size <= 0) throw new IllegalArgumentException("Size must be positive");
        tree = new int[size + 1];
    }

    // Updates the tree at a specific index by adding the given value
    public void update(int index, int value) {
        int n = tree.length;
        for (index++; index < n; index += index & -index) {
            tree[index] += value;
        }
    }

    // Queries the cumulative sum from index 0 to the given index
    public int query(int index) {
        int sum = 0;
        for (index++; index > 0; index -= index & -index) {
            sum += tree[index];
        }
        return sum;
    }

    // Queries the cumulative sum for a range [start, end] (inclusive)
    public int queryRange(int start, int end) {
        return query(end) - (start > 0 ? query(start - 1) : 0);
    }
}

