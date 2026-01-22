package in.nishantapps.zentithllmai.models;

public class GGUFModelFile {
    public String name;
    public long size_bytes;
    public double size_mb;

    public GGUFModelFile() {
        // Required empty constructor for Firestore
    }

    public GGUFModelFile(String name, long size_bytes, double size_mb) {
        this.name = name;
        this.size_bytes = size_bytes;
        this.size_mb = size_mb;
    }
}
