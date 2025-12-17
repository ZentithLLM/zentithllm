package in.nishantapps.zentithllmai.storage;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.models.ModelSpec;

public class ModelStorage {

    public static List<ModelSpec> getAvailableModels() {
        List<ModelSpec> models = new ArrayList<>();

        ModelSpec fake1 = new ModelSpec();
        fake1.modelId = "fake/zentith-small";
        fake1.displayName = "Zentith Small (Fake)";
        fake1.format = "fake";
        fake1.minRamMb = 1024;

        ModelSpec fake2 = new ModelSpec();
        fake2.modelId = "fake/zentith-large";
        fake2.displayName = "Zentith Large (Fake)";
        fake2.format = "fake";
        fake2.minRamMb = 2048;

        models.add(fake1);
        models.add(fake2);

        return models;
    }
}
