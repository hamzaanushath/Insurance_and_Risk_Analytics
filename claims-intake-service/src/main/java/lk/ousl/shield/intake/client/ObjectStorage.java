package lk.ousl.shield.intake.client;

public interface ObjectStorage {

    void store(String key, byte[] bytes, String contentType);
}
