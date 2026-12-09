package net.iagodorea.myFamilyMyLife.storage;

/** Atomic replacement of a complete, versioned family snapshot. One writer per store. */
public interface FamilyStorage extends AutoCloseable {
    String read() throws Exception;
    void write(String snapshot) throws Exception;
    @Override default void close() throws Exception { }
}
