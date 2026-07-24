import java.util.ArrayList;
import java.util.List;

/**
 * Custom N-ary Tree implementation for weapon skill/gear upgrades tree.
 * Academic requirements: showcases hierarchical tree structure and traversals.
 */
public class UpgradeTree {
    public static class UpgradeNode {
        public String id;
        public String name;
        public String description;
        public int cost;
        public boolean purchased;
        public List<UpgradeNode> children;
        public UpgradeNode parent;

        public UpgradeNode(String id, String name, String description, int cost) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.cost = cost;
            this.purchased = false;
            this.children = new ArrayList<>();
            this.parent = null;
        }

        public void addChild(UpgradeNode child) {
            child.parent = this;
            this.children.add(child);
        }

        public UpgradeNode findNode(String nodeId) {
            if (this.id.equals(nodeId)) {
                return this;
            }
            for (UpgradeNode child : children) {
                UpgradeNode found = child.findNode(nodeId);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }

        /**
         * Validates if this node can be upgraded (purchased).
         * A node can be purchased if it is not yet purchased AND its parent has been purchased (or it has no parent).
         */
        public boolean canUpgrade() {
            if (purchased) return false;
            if (parent == null) return true; // Root is theoretically free or always unlocked
            return parent.purchased;
        }
    }

    private UpgradeNode root;

    public UpgradeTree() {
        // Root represents the base gear
        root = new UpgradeNode("gear_root", "Keahlian Memancing", "Modal awal pemancing", 0);
        root.purchased = true; // Root is equipped by default
        initializeTree();
    }

    public UpgradeNode getRoot() {
        return root;
    }

    public UpgradeNode findNode(String id) {
        return root.findNode(id);
    }

    /**
     * Builds the upgrading nodes tree.
     */
    private void initializeTree() {
        // --- JORAN BRANCH ---
        UpgradeNode rod1 = new UpgradeNode("rod_1", "Pancingan Bambu 1", "Pancingan bambu sederhana. Cocok untuk belajar memancing.", 0);
        rod1.purchased = true; // Starter rod equipped

        UpgradeNode rod2 = new UpgradeNode("rod_2", "Pancingan Bambu 2", "Pancingan bambu dengan gagang yang diperkuat.", 300);
        UpgradeNode rod3 = new UpgradeNode("rod_3", "Pancingan Bambu 3", "Pancingan bambu premium yang ringan.", 600);
        UpgradeNode rod4 = new UpgradeNode("rod_4", "Pancingan Kayu 4", "Pancingan kayu jati murah tapi kokoh.", 1000);
        UpgradeNode rod5 = new UpgradeNode("rod_5", "Pancingan Kayu 5", "Pancingan kayu mahoni berukir indah.", 1500);

        UpgradeNode rod7 = new UpgradeNode("rod_7", "Pancingan Fiberglass 7", "Mengurangi kelincahan ikan. Sangat berguna di Laut.", 2200);
        UpgradeNode rod8 = new UpgradeNode("rod_8", "Pancingan Fiberglass 8", "Joran fiberglass dengan cincin senar keramik.", 3100);
        UpgradeNode rod9 = new UpgradeNode("rod_9", "Pancingan Fiberglass 9", "Joran fiberglass berkualitas tinggi, gagang busa.", 4200);
        UpgradeNode rod10 = new UpgradeNode("rod_10", "Pancingan Fiberglass 10", "Pancingan fiberglass dengan kelenturan optimal.", 5500);
        UpgradeNode rod11 = new UpgradeNode("rod_11", "Pancingan Fiberglass 11", "Joran fiberglass profesional berkelas kompetisi.", 7000);

        UpgradeNode rod12 = new UpgradeNode("rod_12", "Pancingan Karbon 12", "Sangat ringan dan kokoh untuk menaklukkan ikan besar.", 9000);
        UpgradeNode rod13 = new UpgradeNode("rod_13", "Pancingan Karbon 13", "Joran karbon fiber dengan struktur berlapis.", 11000);
        UpgradeNode rod14 = new UpgradeNode("rod_14", "Pancingan Karbon 14", "Kelenturan tinggi dengan bahan serat karbon murni.", 13500);
        UpgradeNode rod15 = new UpgradeNode("rod_15", "Pancingan Karbon 15", "Joran karbon profesional, sangat responsif.", 16500);
        UpgradeNode rod16 = new UpgradeNode("rod_16", "Joran Titanium 16", "Joran legendaris dari paduan Titanium murni. Kuat tiada tanding.", 20000);

        root.addChild(rod1);
        rod1.addChild(rod2);
        rod2.addChild(rod3);
        rod3.addChild(rod4);
        rod4.addChild(rod5);
        rod5.addChild(rod7); // Skipping 6
        rod7.addChild(rod8);
        rod8.addChild(rod9);
        rod9.addChild(rod10);
        rod10.addChild(rod11);
        rod11.addChild(rod12);
        rod12.addChild(rod13);
        rod13.addChild(rod14);
        rod14.addChild(rod15);
        rod15.addChild(rod16);

        // --- MATA KAIL BRANCH ---
        UpgradeNode basicHook = new UpgradeNode("basic_hook", "Kail Super I",
                "Kail awal dengan bentuk tajam dan stabil untuk semua jenis perairan.", 0);
        basicHook.purchased = true;
        UpgradeNode barbedHook = new UpgradeNode("barbed_hook", "Kail Super II",
                "Kail berduri berdaya cengkeram tinggi. Meningkatkan progress tangkapan sebesar 20%.", 1500);
        UpgradeNode poisonHook = new UpgradeNode("poison_hook", "Kail Beracun",
                "Kail berlapis racun khusus. Membuka mekanik QTE yang melemahkan ikan.", 4500);

        root.addChild(basicHook);
        basicHook.addChild(barbedHook);
        barbedHook.addChild(poisonHook);
    }

    /**
     * Traverses the tree and collects all nodes in depth-first order.
     */
    public List<UpgradeNode> getAllNodes() {
        List<UpgradeNode> list = new ArrayList<>();
        dfsCollect(root, list);
        return list;
    }

    private void dfsCollect(UpgradeNode node, List<UpgradeNode> list) {
        list.add(node);
        for (UpgradeNode child : node.children) {
            dfsCollect(child, list);
        }
    }
}
