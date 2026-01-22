package in.nishantapps.zentithllmai.models;

public class ModelSpec {

    // Identity
    public String modelId;        // deepseek-ai/deepseek-r1
    public String displayName;    // DeepSeek R1 (1.5B)
    public String source;         // huggingface

    // File info
    public String fileName;
    public long fileSizeBytes;
    public String sha256;
    public String localPath;
    public String format;
    public String quantization;
    public int minRamMb;
    public int recommendedThreads;
    public String license;
    public String description;

    public String getModelId() {
        return modelId;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public void setFileSizeBytes(long fileSizeBytes) {
        this.fileSizeBytes = fileSizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public void setSha256(String sha256) {
        this.sha256 = sha256;
    }

    public String getLocalPath() {
        return localPath;
    }

    public void setLocalPath(String localPath) {
        this.localPath = localPath;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getQuantization() {
        return quantization;
    }

    public void setQuantization(String quantization) {
        this.quantization = quantization;
    }

    public int getMinRamMb() {
        return minRamMb;
    }

    public void setMinRamMb(int minRamMb) {
        this.minRamMb = minRamMb;
    }

    public int getRecommendedThreads() {
        return recommendedThreads;
    }

    public void setRecommendedThreads(int recommendedThreads) {
        this.recommendedThreads = recommendedThreads;
    }

    public String getLicense() {
        return license;
    }

    public void setLicense(String license) {
        this.license = license;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
    @Override
    public String toString() {
        return displayName;
    }
}
