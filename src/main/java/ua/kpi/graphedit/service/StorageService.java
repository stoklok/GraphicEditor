package ua.kpi.graphedit.service;

import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.soa.IService;

import java.util.HashMap;
import java.util.Map;

public class StorageService implements IService {
    private final Map<Integer, int[]> layerImages = new HashMap<>();
    private int loadCount;

    @Override public String name() { return "StorageService"; }
    @Override public void start() { }
    @Override public void stop() { layerImages.clear(); }

    public void saveLayerSize(int id, int w, int h, int fill) {
        layerImages.put(id, new int[]{w, h, fill});
    }

    public RasterLayer loadLayer(int id, String name) {
        loadCount++;
        int[] d = layerImages.get(id);
        return new RasterLayer(name, d[0], d[1], d[2]);
    }

    public int loadCount() { return loadCount; }
}
