import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom Graph implementation for mapping fishing locations and sea routes.
 * Academic requirements: showcases graphs, adjacency, and path verification.
 */
public class LocationGraph {
    public static class LocationNode {
        public String id;
        public String name;
        public int x; // for UI drawing
        public int y; // for UI drawing
        public String requiredRodClass; // rods requirements from tree
        public String description;

        public LocationNode(String id, String name, int x, int y, String requiredRodClass, String description) {
            this.id = id;
            this.name = name;
            this.x = x;
            this.y = y;
            this.requiredRodClass = requiredRodClass;
            this.description = description;
        }
    }

    private List<LocationNode> nodes;
    private Map<String, List<LocationNode>> adjacencyList;

    public LocationGraph() {
        this.nodes = new ArrayList<>();
        this.adjacencyList = new HashMap<>();
        initializeGraph();
    }

    public List<LocationNode> getNodes() {
        return nodes;
    }

    public List<LocationNode> getAdjacentNodes(String id) {
        return adjacencyList.getOrDefault(id, new ArrayList<>());
    }

    public LocationNode findNode(String id) {
        for (LocationNode node : nodes) {
            if (node.id.equals(id)) {
                return node;
            }
        }
        return null;
    }

    private void initializeGraph() {
        // Create 2 locations: Sungai (danau) and Laut Lepas (laut)
        LocationNode sungai = new LocationNode("danau", "♣ Sungai Danau", 400, 300, "gear_root", "Danau tenang dengan arus air tawar dangkal.");
        LocationNode laut = new LocationNode("laut", "≈ Laut Lepas", 800, 300, "rod_7", "Perairan dalam berombak besar. Membutuhkan Joran Fiberglass (Pancingan 7).");

        addNode(sungai);
        addNode(laut);

        // Add direct route/edge
        addEdge("danau", "laut");
    }

    public void addNode(LocationNode node) {
        nodes.add(node);
        adjacencyList.putIfAbsent(node.id, new ArrayList<>());
    }

    public void addEdge(String fromId, String toId) {
        LocationNode fromNode = findNode(fromId);
        LocationNode toNode = findNode(toId);

        if (fromNode != null && toNode != null) {
            adjacencyList.get(fromId).add(toNode);
            adjacencyList.get(toId).add(fromNode); // bidirectional
        }
    }

    /**
     * Checks if there's a direct edge between two locations.
     */
    public boolean hasRoute(String fromId, String toId) {
        if (fromId.equals(toId)) return true;
        List<LocationNode> adj = adjacencyList.get(fromId);
        if (adj == null) return false;
        for (LocationNode n : adj) {
            if (n.id.equals(toId)) return true;
        }
        return false;
    }
}
