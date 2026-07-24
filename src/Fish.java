public class Fish {
    public String name;
    public int price;
    public int weight;
    public String rarity;
    public String imagePath;
    public String depth; // "shallow", "mid", "deep"

    public Fish(String name, int price, int weight, String rarity, String imagePath, String depth) {
        this.name = name;
        this.price = price;
        this.weight = weight;
        this.rarity = rarity;
        this.imagePath = imagePath;
        this.depth = depth;
    }
}